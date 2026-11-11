package top.zelius.ui.clickgui.tempu.impl;

import java.util.ArrayList;

import top.zelius.Tempu;
import top.zelius.module.impl.api.Category;
import lombok.Getter;

/** Una categoria (pestana de la ventana) con las tarjetas de sus modulos. */
public class CategoryComp {
	private final ArrayList<ModuleComp> modulesInCategory = new ArrayList<>();
	@Getter
	private final Category category;

	public CategoryComp(Category category) {
		this.category = category;
		Tempu.instance.getModuleManager().getCategory(category)
				.forEach(mod -> modulesInCategory.add(new ModuleComp(mod, this)));
	}

	public ArrayList<ModuleComp> getModules() {
		return modulesInCategory;
	}
}
