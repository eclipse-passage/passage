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
import java.util.Objects;
import java.util.function.Supplier;

import org.bouncycastle.jce.provider.BouncyCastleProvider;
import org.eclipse.passage.lic.api.LicensedProduct;
import org.eclipse.passage.lic.api.LicensingException;
import org.eclipse.passage.lic.api.io.DigestExpectation;
import org.eclipse.passage.lic.api.io.EncryptionAlgorithm;
import org.eclipse.passage.lic.api.io.EncryptionKeySize;
import org.eclipse.passage.lic.api.io.StreamCodec;
import org.eclipse.passage.lic.security.NativeRsaKeys;

/**
 * @since 4.9
 */
public final class BcRsaStreamCodec implements StreamCodec {

	private final Supplier<LicensedProduct> product;
	private final EncryptionAlgorithm algorithm = new EncryptionAlgorithm.RSA();
	private final EncryptionKeySize keySize = new EncryptionKeySize.Of(2048);
	private final Provider provider = new BouncyCastleProvider();

	public BcRsaStreamCodec(Supplier<LicensedProduct> product) {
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
		Objects.requireNonNull(publicKey, "BcRsaStreamCodec::createKeyPair::publicKey"); //$NON-NLS-1$
		Objects.requireNonNull(privateKey, "BcRsaStreamCodec::createKeyPair::privateKey"); //$NON-NLS-1$
		Objects.requireNonNull(username, "BcRsaStreamCodec::createKeyPair::username"); //$NON-NLS-1$
		Objects.requireNonNull(password, "BcRsaStreamCodec::createKeyPair::password"); //$NON-NLS-1$
		new NativeRsaKeys(product, algorithm, keySize, provider).generateKeys(privateKey, publicKey);
	}

	@SuppressWarnings({ "resource", "restriction" })
	@Override
	public void encode(InputStream input, OutputStream output, InputStream key, String username, String password)
			throws LicensingException {
		Objects.requireNonNull(input, "BcRsaStreamCodec::encode::input"); //$NON-NLS-1$
		Objects.requireNonNull(output, "BcRsaStreamCodec::encode::output"); //$NON-NLS-1$
		Objects.requireNonNull(key, "BcRsaStreamCodec::encode::key"); //$NON-NLS-1$ ;
		Objects.requireNonNull(username, "BcRsaStreamCodec::encode::username"); //$NON-NLS-1$
		Objects.requireNonNull(password, "BcRsaStreamCodec::encode::password"); //$NON-NLS-1$
		new NativeRsaKeys(product, algorithm, keySize, provider).encode(input, output, key);
	}

	@SuppressWarnings({ "resource", "restriction" })
	@Override
	public void decode(InputStream input, OutputStream output, InputStream key, DigestExpectation digest)
			throws LicensingException {
		Objects.requireNonNull(input, "BcRsaStreamCodec::decode::input"); //$NON-NLS-1$
		Objects.requireNonNull(output, "BcRsaStreamCodec::decode::output"); //$NON-NLS-1$
		Objects.requireNonNull(key, "BcRsaStreamCodec::decode::key"); //$NON-NLS-1$ ;
		Objects.requireNonNull(digest, "BcRsaStreamCodec::decode::digest"); //$NON-NLS-1$
		new NativeRsaKeys(product, algorithm, keySize, provider).decode(input, output, key, digest);
	}

	@Override
	public String toString() {
		return BouncyCastleProvider.PROVIDER_NAME + ";" + algorithm.name() + ";" + keySize.size(); //$NON-NLS-1$ //$NON-NLS-2$
	}

}
