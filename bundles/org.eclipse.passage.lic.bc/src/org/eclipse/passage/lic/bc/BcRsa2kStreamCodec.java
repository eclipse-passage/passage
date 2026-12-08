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
import java.security.spec.AlgorithmParameterSpec;
import java.security.spec.MGF1ParameterSpec;
import java.util.Objects;
import java.util.function.Supplier;

import javax.crypto.spec.OAEPParameterSpec;
import javax.crypto.spec.PSource;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.eclipse.passage.lic.api.LicensedProduct;
import org.eclipse.passage.lic.api.LicensingException;
import org.eclipse.passage.lic.api.io.DigestExpectation;
import org.eclipse.passage.lic.api.io.EncryptionAlgorithm;
import org.eclipse.passage.lic.api.io.EncryptionKeySize;
import org.eclipse.passage.lic.api.io.StreamCodec;
import org.eclipse.passage.lic.security.NativeRsa;

/**
 * @since 4.9
 */
public final class BcRsa2kStreamCodec implements StreamCodec {

	private final Supplier<LicensedProduct> product;
	private final EncryptionAlgorithm algorithm = new EncryptionAlgorithm.RSA();
	private final EncryptionKeySize keySize = new EncryptionKeySize.Of(2048);
	private final String transformation = "RSA/ECB/OAEPWithSHA-256AndMGF1Padding"; //$NON-NLS-1$
	private final Provider provider = new BouncyCastleProvider();
	private final AlgorithmParameterSpec params = new OAEPParameterSpec(//
			"SHA-256", //$NON-NLS-1$
			"MGF1", //$NON-NLS-1$
			new MGF1ParameterSpec("SHA-256"), //$NON-NLS-1$
			PSource.PSpecified.DEFAULT);

	public BcRsa2kStreamCodec(Supplier<LicensedProduct> product) {
		this.product = product;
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

	@SuppressWarnings({ "resource", "restriction" })
	@Override
	public void createKeyPair(OutputStream publicKey, OutputStream privateKey, String username, String password)
			throws LicensingException {
		Objects.requireNonNull(publicKey, "BcRsa2kStreamCodec::createKeyPair::publicKey"); //$NON-NLS-1$
		Objects.requireNonNull(privateKey, "BcRsa2kStreamCodec::createKeyPair::privateKey"); //$NON-NLS-1$
		Objects.requireNonNull(username, "BcRsa2kStreamCodec::createKeyPair::username"); //$NON-NLS-1$
		Objects.requireNonNull(password, "BcRsa2kStreamCodec::createKeyPair::password"); //$NON-NLS-1$
		new NativeRsa(product, algorithm, keySize, transformation, params, provider).generateKeys(privateKey,
				publicKey);
	}

	@SuppressWarnings({ "resource", "restriction" })
	@Override
	public void encode(InputStream input, OutputStream output, InputStream key, String username, String password)
			throws LicensingException {
		Objects.requireNonNull(input, "BcRsa2kStreamCodec::encode::input"); //$NON-NLS-1$
		Objects.requireNonNull(output, "BcRsa2kStreamCodec::encode::output"); //$NON-NLS-1$
		Objects.requireNonNull(key, "BcRsa2kStreamCodec::encode::key"); //$NON-NLS-1$ ;
		Objects.requireNonNull(username, "BcRsa2kStreamCodec::encode::username"); //$NON-NLS-1$
		Objects.requireNonNull(password, "BcRsa2kStreamCodec::encode::password"); //$NON-NLS-1$
		new NativeRsa(product, algorithm, keySize, transformation, params, provider).encode(input, output, key);
	}

	@SuppressWarnings({ "resource", "restriction" })
	@Override
	public void decode(InputStream input, OutputStream output, InputStream key, DigestExpectation digest)
			throws LicensingException {
		Objects.requireNonNull(input, "BcRsa2kStreamCodec::decode::input"); //$NON-NLS-1$
		Objects.requireNonNull(output, "BcRsa2kStreamCodec::decode::output"); //$NON-NLS-1$
		Objects.requireNonNull(key, "BcRsa2kStreamCodec::decode::key"); //$NON-NLS-1$ ;
		Objects.requireNonNull(digest, "BcRsa2kStreamCodec::decode::digest"); //$NON-NLS-1$
		new NativeRsa(product, algorithm, keySize, transformation, params, provider).decode(input, output, key, digest);
	}

	@Override
	public String toString() {
		return BouncyCastleProvider.PROVIDER_NAME + ";" + algorithm.name() + ";" + keySize.size() //$NON-NLS-1$ //$NON-NLS-2$
				+ ";" + transformation; //$NON-NLS-1$
	}

}
