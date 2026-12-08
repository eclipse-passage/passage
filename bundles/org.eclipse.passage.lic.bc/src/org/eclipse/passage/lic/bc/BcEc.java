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
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.security.InvalidAlgorithmParameterException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.Provider;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.security.spec.AlgorithmParameterSpec;
import java.util.Base64;
import java.util.function.Supplier;

import javax.crypto.Cipher;

import org.bouncycastle.asn1.nist.NISTObjectIdentifiers;
import org.bouncycastle.asn1.pkcs.PrivateKeyInfo;
import org.bouncycastle.asn1.x509.SubjectPublicKeyInfo;
import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.bouncycastle.openssl.PEMParser;
import org.bouncycastle.openssl.jcajce.JcaPEMKeyConverter;
import org.bouncycastle.openssl.jcajce.JcaPEMWriter;
import org.bouncycastle.openssl.jcajce.JcaPKCS8Generator;
import org.bouncycastle.openssl.jcajce.JceOpenSSLPKCS8DecryptorProviderBuilder;
import org.bouncycastle.openssl.jcajce.JceOpenSSLPKCS8EncryptorBuilder;
import org.bouncycastle.operator.InputDecryptorProvider;
import org.bouncycastle.operator.OperatorCreationException;
import org.bouncycastle.pkcs.PKCS8EncryptedPrivateKeyInfo;
import org.bouncycastle.pkcs.PKCSException;
import org.eclipse.passage.lic.api.LicensedProduct;
import org.eclipse.passage.lic.api.LicensingException;
import org.eclipse.passage.lic.api.io.EncryptionAlgorithm;
import org.eclipse.passage.lic.internal.bc.i18n.BcMessages;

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

	private void persist(PrivateKey key, OutputStream target, String error) throws LicensingException {
		JceOpenSSLPKCS8EncryptorBuilder builder = new JceOpenSSLPKCS8EncryptorBuilder(
				NISTObjectIdentifiers.id_aes256_CBC);
		builder.setProvider(BouncyCastleProvider.PROVIDER_NAME);
		builder.setRandom(new SecureRandom());
		builder.setPassword(charify());
		try (OutputStreamWriter osw = new OutputStreamWriter(target); JcaPEMWriter pemWriter = new JcaPEMWriter(osw)) {
			pemWriter.writeObject(new JcaPKCS8Generator(key, builder.build()));
		} catch (IOException e) {
			throw new LicensingException(BcMessages.getString(error), e); // $NON-NLS-1$
		} catch (OperatorCreationException e) {
			throw new LicensingException(BcMessages.getString(error), e); // $NON-NLS-1$
		}
	}

	private void persist(PublicKey key, OutputStream target, String error) throws LicensingException {
		try (OutputStreamWriter osw = new OutputStreamWriter(target); JcaPEMWriter pem = new JcaPEMWriter(osw)) {
			pem.writeObject(key);
		} catch (IOException e) {
			throw new LicensingException(BcMessages.getString(error), e); // $NON-NLS-1$
		}
	}

	void encode(InputStream input, OutputStream output, InputStream key) throws LicensingException {
		try {
			PublicKey pk = loadPublicKey(key);
			Cipher cipher = Cipher.getInstance(transformation, provider);
			cipher.init(Cipher.ENCRYPT_MODE, pk);
			byte[] encrypted = cipher.doFinal(input.readAllBytes());
			output.write(Base64.getEncoder().encode(encrypted));
		} catch (Exception e) {
			throw new LicensingException(e);
		}
	}

	private PublicKey loadPublicKey(InputStream key) throws LicensingException {
		try (InputStreamReader fr = new InputStreamReader(key); PEMParser pem = new PEMParser(fr)) {
			Object object = pem.readObject();
			JcaPEMKeyConverter converter = new JcaPEMKeyConverter().setProvider(BouncyCastleProvider.PROVIDER_NAME);
			if (object instanceof SubjectPublicKeyInfo sbki) {
				return converter.getPublicKey(sbki);
			} else {
				throw new LicensingException(BcMessages.getString("BcEc_e_public_format")); //$NON-NLS-1$
			}
		} catch (IOException e) {
			throw new LicensingException(BcMessages.getString("BcEc_e_public_reading"), e); //$NON-NLS-1$
		}
	}

	void decode(InputStream input, OutputStream output, InputStream key) throws LicensingException {
		try {
			PrivateKey pk = loadPrivateKey(key);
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

	private PrivateKey loadPrivateKey(InputStream key) throws LicensingException {
		try (InputStreamReader fr = new InputStreamReader(key); PEMParser pem = new PEMParser(fr)) {
			Object object = pem.readObject();
			if (object instanceof PKCS8EncryptedPrivateKeyInfo encrypted) {
				InputDecryptorProvider decryptor = new JceOpenSSLPKCS8DecryptorProviderBuilder()
						.setProvider(BouncyCastleProvider.PROVIDER_NAME).build(charify());
				PrivateKeyInfo decrypted = encrypted.decryptPrivateKeyInfo(decryptor);
				return new JcaPEMKeyConverter().setProvider(BouncyCastleProvider.PROVIDER_NAME)
						.getPrivateKey(decrypted);
			}
			throw new LicensingException(BcMessages.getString("BcEc_e_private_format")); //$NON-NLS-1$
		} catch (IOException e) {
			throw new LicensingException(BcMessages.getString("BcEc_e_private_reading"), e); //$NON-NLS-1$
		} catch (OperatorCreationException | PKCSException e) {
			throw new LicensingException(BcMessages.getString("BcEc_e_private_decoding"), e); //$NON-NLS-1$
		}
	}

	private byte[] decode64(byte[] all) {
		String base64 = new String(all, StandardCharsets.UTF_8).replaceAll("\\s", ""); //$NON-NLS-1$ //$NON-NLS-2$
		return Base64.getDecoder().decode(base64);
	}

	private char[] charify() {
		return (product.get().identifier() + "_" + product.get().version()).toCharArray(); //$NON-NLS-1$
	}

}
