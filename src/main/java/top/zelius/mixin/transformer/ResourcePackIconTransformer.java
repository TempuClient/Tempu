package top.zelius.mixin.transformer;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

import net.minecraft.launchwrapper.IClassTransformer;

/**
 * Makes {@code AbstractResourcePack#getPackImage} return a 64x64 icon by routing its
 * result through {@code ResourcePackImageScaler}.
 */
public class ResourcePackIconTransformer implements IClassTransformer {

	private static final String TARGET_CLASS = "net.minecraft.client.resources.AbstractResourcePack";
	private static final String SCALER_OWNER = "top/zelius/utils/hook/ResourcePackImageScaler";
	private static final String SCALER_METHOD = "scalePackImage";
	private static final String IMAGE_DESC = "()Ljava/awt/image/BufferedImage;";
	private static final String SCALER_DESC = "(Ljava/awt/image/BufferedImage;)Ljava/awt/image/BufferedImage;";

	@Override
	public byte[] transform(String name, String transformedName, byte[] bytes) {
		if (!TARGET_CLASS.equals(transformedName)) {
			return bytes;
		}

		ClassNode classNode = new ClassNode();
		new ClassReader(bytes).accept(classNode, 0);
		classNode.methods.stream().filter(this::isGetPackImage).forEach(this::scaleReturnValue);

		ClassWriter writer = new ClassWriter(0);
		classNode.accept(writer);
		return writer.toByteArray();
	}

	private boolean isGetPackImage(MethodNode method) {
		return (method.name.equals("getPackImage") || method.name.equals("func_110586_a"))
				&& method.desc.equals(IMAGE_DESC);
	}

	private void scaleReturnValue(MethodNode method) {
		for (AbstractInsnNode insn : method.instructions.toArray()) {
			if (insn.getOpcode() == Opcodes.ARETURN) {
				method.instructions.insertBefore(insn,
						new MethodInsnNode(Opcodes.INVOKESTATIC, SCALER_OWNER, SCALER_METHOD, SCALER_DESC, false));
			}
		}
	}
}
