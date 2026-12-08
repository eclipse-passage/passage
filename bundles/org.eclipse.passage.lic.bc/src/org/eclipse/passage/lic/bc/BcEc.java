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
package org.eclipse.passage.lic.bc;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.Key;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.PublicKey;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;
import java.util.Objects;
import java.util.function.Supplier;

import javax.crypto.Cipher;

import org.eclipse.passage.lic.api.LicensedProduct;
import org.eclipse.passage.lic.api.LicensingException;
import org.eclipse.passage.lic.api.io.DigestExpectation;
import org.eclipse.passage.lic.api.io.EncryptionAlgorithm;
import org.eclipse.passage.lic.internal.bc.i18n.BcMessages;
import org.eclipse.passage.lic.security.NativeDigest;

final class BcEc {

	private final Supplier<LicensedProduct> product;
	private final EncryptionAlgorithm algorithm;
	private final AlgorithmParameterSpec params;
	private final String transformation;
	private final Provider provider;

	BcEc(Supplier<LicensedProduct> product, EncryptionAlgorithm algorithm, AlgorithmParameterSpec params,
			String transformation, Provider provider) {
		this.product = product;
		this.algorithm = algorithm;
		this.params = params;
		this.transformation = transformation;
		this.provider = provider;
	}

	@SuppressWarnings("restriction")
	private void verifyKey(DigestExpectation digest, byte[] key) throws LicensingException {
		if (!digest.expected()) {
			return;
		}
		if (Objects.deepEquals(new NativeDigest(key).get(), digest.value())) {
			return;
		}
		throw new LicensingException(//
				String.format(BcMessages.getString("BcEc_encode_error_digest"), product)); //$NON-NLS-1$
	}

	void generateKeys(OutputStream publicKey, OutputStream privateKey) throws LicensingException {
		try {
			KeyPairGenerator generator = KeyPairGenerator.getInstance(algorithm.name(), provider);
			generator.initialize(params);
			KeyPair pair = generator.generateKeyPair();
			persist(pair.getPrivate(), //
					privateKey, "BcStreamCodec_create_keys_error_private"); //$NON-NLS-1$
			persist(pair.getPublic(), //
					publicKey, "BcStreamCodec_create_keys_error_public");//$NON-NLS-1$
		} catch (NoSuchAlgorithmException e) {
			throw new LicensingException(e);
		} catch (InvalidAlgorithmParameterException e) {
			throw new LicensingException(e);
		}
	}

	private void persist(Key key, OutputStream target, String error) throws LicensingException {
		try (OutputStream b64 = Base64.getMimeEncoder(64, new byte[] { '\n' }).wrap(target)) {
			b64.write(key.getEncoded());
			b64.flush();
		} catch (IOException e) {
			throw new LicensingException(BcMessages.getString(error), e); // $NON-NLS-1$
		}
	}

	void encode(InputStream input, OutputStream output, InputStream key) throws LicensingException {
		try {
			X509EncodedKeySpec spec = new X509EncodedKeySpec(decode64(key.readAllBytes()));
			KeyFactory factory = KeyFactory.getInstance(algorithm.name(), provider);
			PublicKey pk = factory.generatePublic(spec);
			Cipher cipher = Cipher.getInstance(transformation, provider);
			cipher.init(Cipher.ENCRYPT_MODE, pk);
			byte[] encryptedBytes = cipher.doFinal(input.readAllBytes());
			output.write(Base64.getEncoder().encode(encryptedBytes));
		} catch (Exception e) {
			throw new LicensingException(e);
		}
	}

	void decode(InputStream input, OutputStream output, InputStream key, DigestExpectation digest)
			throws LicensingException {
		try {
			byte[] all = key.readAllBytes();
			verifyKey(digest, all);
			PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(decode64(all));
			KeyFactory factory = KeyFactory.getInstance(algorithm.name(), provider);
			PrivateKey pk = factory.generatePrivate(spec);
			Cipher cipher = Cipher.getInstance(transformation, provider);
			cipher.init(Cipher.DECRYPT_MODE, pk);
			byte[] decryptedBytes = cipher.doFinal(decode64(input.readAllBytes()));
			output.write(decryptedBytes);
		} catch (LicensingException e) {
			throw e;
		} catch (Exception e) {
			throw new LicensingException(e);
		}
	}

	private byte[] decode64(byte[] all) {
		String base64 = new String(all, StandardCharsets.UTF_8).replaceAll("\\s", ""); //$NON-NLS-1$ //$NON-NLS-2$
		return Base64.getDecoder().decode(base64);
	}

}
