package $packageName$;

import jakarta.annotation.PostConstruct;

import org.eclipse.e4.ui.model.application.MApplication;
import org.eclipse.passage.lic.base.BaseFeatureIdentifier;
import org.eclipse.swt.widgets.Composite;

import $packageName$.magic.Creatures;
import $packageName$.magic.service.Magic;
import $packageName$.magic.service.PrinceToFrogMagic;
import $packageName$.magic.service.Shape;

public final class PrincesPart {

	@PostConstruct
	public void postConstruct(Composite parent, MApplication application) {
		Creatures creatures = application.getContext().get(Creatures.class);
		Magic magic = application.getContext().get(PrinceToFrogMagic.class);
		new CreaturesView(creatures, Shape.PRINCE, magic, new BaseFeatureIdentifier("EvilWitch")).install(parent); //NON-NLS-1
	}

}