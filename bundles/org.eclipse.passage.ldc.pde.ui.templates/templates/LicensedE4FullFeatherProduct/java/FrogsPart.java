package $packageName$;

import jakarta.annotation.PostConstruct;

import org.eclipse.e4.ui.model.application.MApplication;
import org.eclipse.passage.lic.base.BaseFeatureIdentifier;
import org.eclipse.swt.widgets.Composite;

import $packageName$.magic.Creatures;
import $packageName$.magic.service.FrogToPrinceMagic;
import $packageName$.magic.service.Magic;
import $packageName$.magic.service.Shape;

public final class FrogsPart {

	@PostConstruct
	public void postConstruct(Composite parent, MApplication application) {
		Creatures creatures = application.getContext().get(Creatures.class);
		Magic magic = application.getContext().get(FrogToPrinceMagic.class);
		new CreaturesView(creatures, Shape.FROG, magic, new BaseFeatureIdentifier("GoodWitch")).install(parent); //NON-NLS-1
	}

}