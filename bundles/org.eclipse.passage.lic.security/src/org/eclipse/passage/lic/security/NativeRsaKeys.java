/*******************************************************************************
 * Copyright (c) 2026 ArSysOp
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/.
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     ArSysOp - initial API and implementation; further evolution
 *******************************************************************************/
package org.eclipse.passage.lic.security;

import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.FilterOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.PublicKey;
import java.security.interfaces.RSAPublicKey;
import java.security.spec.MGF1ParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;

import javax.crypto.Cipher;
import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;

import org.eclipse.passage.lic.api.LicensedProduct;
import org.eclipse.passage.lic.api.LicensingException;
import org.eclipse.passage.lic.api.io.DigestExpectation;
import org.eclipse.passage.lic.api.io.EncryptionAlgorithm;
import org.eclipse.passage.lic.api.io.EncryptionKeySize;
import org.eclipse.passage.lic.internal.security.i18n.SecurityMessages;

public final class NativeRsaKeys {

	private static final String PRIVATE_KEY = "PRIVATE KEY"; //$NON-NLS-1$
	private static final String PUBLIC_KEY = "PUBLIC KEY"; //$NON-NLS-1$

	private final Supplier<LicensedProduct> product;
	private final EncryptionAlgorithm algorithm;
	private final EncryptionKeySize keySize;
	private final Optional<Provider> provider;

	public NativeRsaKeys(Supplier<LicensedProduct> product, EncryptionAlgorithm algorithm, EncryptionKeySize keySize) {
		this.product = Objects.requireNonNull(product);
		this.algorithm = Objects.requireNonNull(algorithm);
		this.keySize = Objects.requireNonNull(keySize);
		this.provider = Optional.empty();
	}

	public NativeRsaKeys(Supplier<LicensedProduct> product, EncryptionAlgorithm algorithm, EncryptionKeySize keySize,
			Provider provider) {
		this.product = Objects.requireNonNull(product);
		this.algorithm = Objects.requireNonNull(algorithm);
		this.keySize = Objects.requireNonNull(keySize);
		this.provider = Optional.of(provider);
	}

	private void verifyKey(DigestExpectation digest, byte[] key) throws LicensingException {
		if (!digest.expected()) {
			return;
		}
		if (Objects.deepEquals(new NativeDigest(key).get(), digest.value())) {
			return;
		}
		throw new LicensingException(//
				String.format(SecurityMessages.getString("NativeRsaKeys_encode_error_digest"), product)); //$NON-NLS-1$
	}

	public void generateKeys(OutputStream publicKey, OutputStream privateKey) throws LicensingException {
		try {
			KeyPairGenerator generator = provider.isPresent()
					? KeyPairGenerator.getInstance(algorithm.name(), provider.get())
					: KeyPairGenerator.getInstance(algorithm.name());
			generator.initialize(keySize.size());
			KeyPair pair = generator.generateKeyPair();
			persist(pair.getPrivate(), //
					PRIVATE_KEY, privateKey, //
					"NativeRsaKeys_create_keys_error_private"); //$NON-NLS-1$
			persist(pair.getPublic(), //
					PUBLIC_KEY, publicKey, //
					"NativeRsaKeys_create_keys_error_public");//$NON-NLS-1$
		} catch (NoSuchAlgorithmException e) {
			throw new LicensingException(e);
		}
	}

	private void persist(Key key, String type, OutputStream target, String error) throws LicensingException {
		PrintWriter writer = new PrintWriter(target, false, StandardCharsets.US_ASCII);
		writer.printf(begin(type));
		writer.printf("\n"); //$NON-NLS-1$
		writer.flush();
		OutputStream noclose = new FilterOutputStream(target) {
			@Override
			public void close() throws IOException {
				flush();
			}
		};
		try (OutputStream b64 = Base64.getMimeEncoder(64, new byte[] { '\n' }).wrap(noclose)) {
			b64.write(key.getEncoded());
			b64.flush();
		} catch (IOException e) {
			throw new LicensingException(SecurityMessages.getString(error), e); // $NON-NLS-1$
		}
		writer.printf("\n"); //$NON-NLS-1$
		writer.printf(end(type));
		writer.printf("\n"); //$NON-NLS-1$
		writer.flush();
	}

	private String begin(String type) {
		return String.format("-----BEGIN %s-----", type); //$NON-NLS-1$
	}

	private String end(String type) {
		return String.format("-----END %s-----", type); //$NON-NLS-1$
	}

	public void encode(InputStream input, OutputStream output, InputStream key) throws LicensingException {
		try {
			byte[] all = key.readAllBytes();
			X509EncodedKeySpec spec = new X509EncodedKeySpec(decode64(all, PUBLIC_KEY));
			KeyFactory factory = provider.isPresent() ? KeyFactory.getInstance(algorithm.name(), provider.get())
					: KeyFactory.getInstance(algorithm.name());
			PublicKey pk = factory.generatePublic(spec);
			int max = ((RSAPublicKey) pk).getModulus().bitLength() / 8 - 66;
			processFile(input, output, pk, Cipher.ENCRYPT_MODE, max);
		} catch (Exception e) {
			throw new LicensingException(e);
		}
	}

	public void decode(InputStream input, OutputStream output, InputStream key, DigestExpectation digest)
			throws LicensingException {
		try {
			byte[] all = key.readAllBytes();
			verifyKey(digest, all);
			PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(decode64(all, PRIVATE_KEY));
			KeyFactory factory = provider.isPresent() ? KeyFactory.getInstance(algorithm.name(), provider.get())
					: KeyFactory.getInstance(algorithm.name());
			PrivateKey pk = factory.generatePrivate(spec);
			int max = ((java.security.interfaces.RSAPrivateKey) pk).getModulus().bitLength() / 8;
			processFile(input, output, pk, Cipher.DECRYPT_MODE, max);
		} catch (LicensingException e) {
			throw e;
		} catch (Exception e) {
			throw new LicensingException(e);
		}
	}

	private byte[] decode64(byte[] all, String type) {
		String base64 = new String(all, StandardCharsets.UTF_8)//
				.replace(begin(type), "") //$NON-NLS-1$
				.replace(end(type), "") //$NON-NLS-1$
				.replaceAll("\\s", ""); //$NON-NLS-1$ //$NON-NLS-2$
		return Base64.getDecoder().decode(base64);
	}

	private void processFile(InputStream input, OutputStream output, Key key, int mode, int max) throws Exception {
		// FIXME: AF: perhaps we need to introduce EncryptionTransformationList
		String transformation = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"; //$NON-NLS-1$
		Cipher cipher = provider.isPresent() ? Cipher.getInstance(transformation, provider.get())
				: Cipher.getInstance(transformation);
		OAEPParameterSpec oaep = new OAEPParameterSpec(//
				"SHA-256", //$NON-NLS-1$
				"MGF1", //$NON-NLS-1$
				new MGF1ParameterSpec("SHA-256"), //$NON-NLS-1$
				PSource.PSpecified.DEFAULT);
		cipher.init(mode, key, oaep);
		try (BufferedInputStream in = new BufferedInputStream(input);
				BufferedOutputStream out = new BufferedOutputStream(output)) {
			byte[] buffer = new byte[max];
			int read;
			while ((read = in.read(buffer)) != -1) {
				out.write(cipher.doFinal(buffer, 0, read));
			}
		}
	}
}
