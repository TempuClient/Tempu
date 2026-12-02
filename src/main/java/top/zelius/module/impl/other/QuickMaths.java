package top.zelius.module.impl.other;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import top.zelius.event.impl.EventLink;
import top.zelius.event.impl.move.PreMotionEvent;
import top.zelius.event.impl.netty.PacketEvent;
import top.zelius.module.impl.Module;
import top.zelius.module.impl.api.Category;
import top.zelius.module.impl.api.ModuleInfo;
import top.zelius.module.setting.impl.BooleanValue;
import top.zelius.module.setting.impl.DescValue;
import top.zelius.module.setting.impl.DoubleSliderValue;
import top.zelius.utils.player.PlayerUtil;
import net.minecraft.network.play.server.S02PacketChat;

@ModuleInfo(name = "QuickMaths", category = Category.Other)
public class QuickMaths extends Module {

  private static final Pattern QUESTION = Pattern.compile("^QUICK MATHS!\\s*Solve:\\s*(.+)$",
      Pattern.CASE_INSENSITIVE);

  private final DescValue info = new DescValue("Solves Pit's Quick Maths event and sends the answer to chat.");
  private final DoubleSliderValue delay = new DoubleSliderValue("Delay ms", 400, 900, 0, 3000, 50);
  private final BooleanValue notify = new BooleanValue("Notify", true);

  private final Random random = new Random();

  private final AtomicReference<Pending> pending = new AtomicReference<>();
  private final AtomicReference<String> notice = new AtomicReference<>();

  private static final class Pending {
    final String answer;
    final long sendAt;

    Pending(String answer, long sendAt) {
      this.answer = answer;
      this.sendAt = sendAt;
    }
  }

  public QuickMaths() {
    this.registerSetting(info, delay, notify);
  }

  @Override
  public void onEnable() {
    pending.set(null);
    notice.set(null);
  }

  @Override
  public void onDisable() {
    pending.set(null);
    notice.set(null);
  }

  @EventLink
  public void onPacket(PacketEvent e) {
    if (!(e.getPacket() instanceof S02PacketChat)) {
      return;
    }
    S02PacketChat chat = (S02PacketChat) e.getPacket();
    if (chat.getType() == 2) {
      return;
    }

    String msg = chat.getChatComponent().getUnformattedText().replaceAll("(?i)§[0-9A-FK-OR]", "").trim();

    if (msg.toUpperCase().startsWith("QUICK MATHS OVER")) {
      pending.set(null);
      return;
    }

    Matcher m = QUESTION.matcher(msg);
    if (!m.matches()) {
      return;
    }

    String expression = m.group(1).trim();
    try {
      String answer = format(MathEval.evaluate(expression));
      long wait = (long) rand(delay.getInputMin(), Math.max(delay.getInputMin(), delay.getInputMax()));
      pending.set(new Pending(answer, System.currentTimeMillis() + wait));
      notice.set("Solving " + expression + " = " + answer + " (sending in " + wait + " ms)");
    } catch (RuntimeException ex) {
      pending.set(null);
      notice.set("Couldn't solve: " + expression);
    }
  }

  @EventLink
  public void onUpdate(PreMotionEvent e) {
    if (!PlayerUtil.inGame()) {
      return;
    }

    String n = notice.getAndSet(null);
    if (n != null && notify.isToggled()) {
      PlayerUtil.send("§9[QuickMaths] §7" + n);
    }

    Pending p = pending.get();
    if (p == null || System.currentTimeMillis() < p.sendAt) {
      return;
    }
    if (pending.compareAndSet(p, null)) {
      mc.thePlayer.sendChatMessage(p.answer);
    }
  }

  private double rand(double min, double max) {
    return min + (max - min) * random.nextDouble();
  }

  private static String format(double v) {
    if (Double.isNaN(v) || Double.isInfinite(v) || Math.abs(v) > 1e15) {
      throw new IllegalArgumentException("Out of range");
    }
    if (Math.abs(v - Math.rint(v)) < 1e-9) {
      return Long.toString((long) Math.rint(v));
    }
    return BigDecimal.valueOf(v).setScale(2, RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
  }

  private static final class MathEval {
    private final String s;
    private int pos;

    private MathEval(String s) {
      this.s = s;
    }

    static double evaluate(String text) {
      MathEval p = new MathEval(text);
      double v = p.parseExpr();
      p.skipSpaces();
      if (p.pos < p.s.length()) {
        throw new IllegalArgumentException("Unexpected '" + p.s.charAt(p.pos) + "'");
      }
      return v;
    }

    private void skipSpaces() {
      while (pos < s.length() && Character.isWhitespace(s.charAt(pos))) {
        pos++;
      }
    }

    private char peek() {
      skipSpaces();
      return pos < s.length() ? s.charAt(pos) : '\0';
    }

    private double parseExpr() {
      double v = parseTerm();
      while (true) {
        char c = peek();
        if (c == '+') {
          pos++;
          v += parseTerm();
        } else if (c == '-' || c == '−') {
          pos++;
          v -= parseTerm();
        } else {
          return v;
        }
      }
    }

    private double parseTerm() {
      double v = parseUnary();
      while (true) {
        char c = peek();
        if (c == 'x' || c == 'X' || c == '*' || c == '×') {
          pos++;
          v *= parseUnary();
        } else if (c == '/' || c == '÷') {
          pos++;
          double d = parseUnary();
          if (d == 0) {
            throw new IllegalArgumentException("Division by zero");
          }
          v /= d;
        } else {
          return v;
        }
      }
    }

    private double parseUnary() {
      char c = peek();
      if (c == '-' || c == '−') {
        pos++;
        return -parseUnary();
      }
      if (c == '+') {
        pos++;
        return parseUnary();
      }
      return parsePow();
    }

    private double parsePow() {
      double base = parsePrimary();
      if (peek() == '^') {
        pos++;
        return Math.pow(base, parseUnary());
      }
      return base;
    }

    private double parsePrimary() {
      char c = peek();
      if (c == '(') {
        pos++;
        double v = parseExpr();
        if (peek() != ')') {
          throw new IllegalArgumentException("Missing ')'");
        }
        pos++;
        return v;
      }
      int start = pos;
      while (pos < s.length() && (Character.isDigit(s.charAt(pos)) || s.charAt(pos) == '.')) {
        pos++;
      }
      if (start == pos) {
        throw new IllegalArgumentException("Number expected at " + pos);
      }
      return Double.parseDouble(s.substring(start, pos));
    }
  }
}
