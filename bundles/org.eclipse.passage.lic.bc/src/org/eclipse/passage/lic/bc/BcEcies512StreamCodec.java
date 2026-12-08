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

import java.io.InputStream;
import java.io.OutputStream;
import java.security.Provider;
import java.security.Security;
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.ECGenParameterSpec;
import java.util.Objects;
import java.util.function.Supplier;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.eclipse.passage.lic.api.LicensedProduct;
import org.eclipse.passage.lic.api.LicensingException;
import org.eclipse.passage.lic.api.io.DigestExpectation;
import org.eclipse.passage.lic.api.io.EncryptionAlgorithm;
import org.eclipse.passage.lic.api.io.EncryptionKeySize;
import org.eclipse.passage.lic.api.io.StreamCodec;

/**
 * @since 4.9
 */
public final class BcEcies512StreamCodec implements StreamCodec {

	private final String brainpoolP512r1 = "brainpoolP512r1"; //$NON-NLS-1$
	private final String transformation = "ECIESwithSHA512"; //$NON-NLS-1$
	private final Supplier<LicensedProduct> product;
	private final EncryptionAlgorithm algorithm = new EncryptionAlgorithm.Of("EC"); //$NON-NLS-1$
	private final EncryptionKeySize keySize = new EncryptionKeySize.Of(512);
	private final Provider provider = new BouncyCastleProvider();
	private final AlgorithmParameterSpec params = new ECGenParameterSpec(brainpoolP512r1);

	public BcEcies512StreamCodec(Supplier<LicensedProduct> product) {
		this.product = product;
		if (Security.getProvider(BouncyCastleProvider.PROVIDER_NAME) == null) {
			Security.addProvider(provider);
		}
	}

	@Override
	public LicensedProduct id() {
		return product.get();
	}

	@Override
	public EncryptionAlgorithm algorithm() {
		return algorithm;
	}

	@Override
	public EncryptionKeySize keySize() {
		return keySize;
	}

	@SuppressWarnings({ "resource" })
	@Override
	public void createKeyPair(OutputStream publicKey, OutputStream privateKey, String username, String password)
			throws LicensingException {
		Objects.requireNonNull(publicKey, "BcEciesStreamCodec::createKeyPair::publicKey"); //$NON-NLS-1$
		Objects.requireNonNull(privateKey, "BcEciesStreamCodec::createKeyPair::privateKey"); //$NON-NLS-1$
		Objects.requireNonNull(username, "BcEciesStreamCodec::createKeyPair::username"); //$NON-NLS-1$
		Objects.requireNonNull(password, "BcEciesStreamCodec::createKeyPair::password"); //$NON-NLS-1$
		new BcEc(product, algorithm, params, transformation, provider).generateKeys(privateKey, publicKey);
	}

	@SuppressWarnings({ "resource" })
	@Override
	public void encode(InputStream input, OutputStream output, InputStream key, String username, String password)
			throws LicensingException {
		Objects.requireNonNull(input, "BcEciesStreamCodec::encode::input"); //$NON-NLS-1$
		Objects.requireNonNull(output, "BcEciesStreamCodec::encode::output"); //$NON-NLS-1$
		Objects.requireNonNull(key, "BcEciesStreamCodec::encode::key"); //$NON-NLS-1$ ;
		Objects.requireNonNull(username, "BcEciesStreamCodec::encode::username"); //$NON-NLS-1$
		Objects.requireNonNull(password, "BcEciesStreamCodec::encode::password"); //$NON-NLS-1$
		new BcEc(product, algorithm, params, transformation, provider).encode(input, output, key);
	}

	@SuppressWarnings({ "resource" })
	@Override
	public void decode(InputStream input, OutputStream output, InputStream key, DigestExpectation digest)
			throws LicensingException {
		Objects.requireNonNull(input, "BcEciesStreamCodec::decode::input"); //$NON-NLS-1$
		Objects.requireNonNull(output, "BcEciesStreamCodec::decode::output"); //$NON-NLS-1$
		Objects.requireNonNull(key, "BcEciesStreamCodec::decode::key"); //$NON-NLS-1$ ;
		Objects.requireNonNull(digest, "BcEciesStreamCodec::decode::digest"); //$NON-NLS-1$
		new BcEc(product, algorithm, params, transformation, provider).decode(input, output, key, digest);
	}

	@Override
	public String toString() {
		return BouncyCastleProvider.PROVIDER_NAME + ";" + algorithm.name() + ";" + brainpoolP512r1 //$NON-NLS-1$ //$NON-NLS-2$
				+ ";" + transformation; //$NON-NLS-1$
	}

}
