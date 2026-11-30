package org.eclipse.passage.lic.security;

import java.io.IOException;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Objects;

import org.eclipse.passage.lic.api.LicensingException;
import org.eclipse.passage.lic.base.io.FileContent;

public final class NativeDigest {

	private final byte[] source;
	private final String algorithm = "SHA-512"; //$NON-NLS-1$

	public NativeDigest(Path source) throws IOException {
		this(new FileContent(source).get());
	}

	public NativeDigest(byte[] source) {
		this.source = Objects.requireNonNull(source);
	}

	public byte[] get() throws LicensingException {
		try {
			MessageDigest digest = MessageDigest.getInstance(algorithm);
			digest.update(source);
			return digest.digest();
		} catch (NoSuchAlgorithmException e) {
			throw new LicensingException(e);
		}
	}

}
