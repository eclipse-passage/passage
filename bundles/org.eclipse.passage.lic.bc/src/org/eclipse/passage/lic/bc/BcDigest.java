/*******************************************************************************
 * Copyright (c) 2020, 2026 ArSysOp
 *
 * This program and the accompanying materials are made available under the
 * terms of the Eclipse Public License 2.0 which is available at
 * https://www.eclipse.org/legal/epl-2.0/.
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     ArSysOp - initial API and implementation
 *******************************************************************************/
package org.eclipse.passage.lic.bc;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Objects;
import java.util.function.Supplier;

import org.bouncycastle.crypto.digests.SHA512Digest;
import org.eclipse.passage.lic.base.io.FileContent;

/**
 * @since 1.1
 */
@Deprecated(forRemoval = true, since = "4.9 (removal in 2027-12 or later)")
public final class BcDigest implements Supplier<byte[]> {

	private final byte[] source;

	@Deprecated(forRemoval = true, since = "4.9 (removal in 2027-12 or later)")
	public BcDigest(byte[] source) {
		Objects.requireNonNull(source, "BcDigest::source"); //$NON-NLS-1$
		this.source = source;
	}

	@Deprecated(forRemoval = true, since = "4.9 (removal in 2027-12 or later)")
	public BcDigest(Path source) throws IOException {
		this(new FileContent(source).get());
	}

	@Deprecated(forRemoval = true, since = "4.9 (removal in 2027-12 or later)")
	@Override
	public byte[] get() {
		SHA512Digest digest = new SHA512Digest();
		digest.reset();
		digest.update(source, 0, source.length);
		byte[] data = new byte[digest.getDigestSize()];
		digest.doFinal(data, 0);
		return data;
	}

}
