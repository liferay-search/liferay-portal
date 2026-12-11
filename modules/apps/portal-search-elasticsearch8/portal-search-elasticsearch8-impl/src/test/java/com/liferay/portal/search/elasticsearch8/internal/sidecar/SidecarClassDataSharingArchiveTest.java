/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.sidecar;

import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Time;
import com.liferay.portal.search.test.util.IdempotentRetryAssert;
import com.liferay.portal.test.log.LogCapture;
import com.liferay.portal.test.log.LogEntry;
import com.liferay.portal.test.log.LoggerTestUtil;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;

import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

/**
 * @author Rodrigo Guedes de Souza
 */
public class SidecarClassDataSharingArchiveTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() throws Exception {
		_sidecarHomePath = Files.createTempDirectory(null);

		Path sidecarLibPath = Files.createDirectory(
			_sidecarHomePath.resolve("lib"));

		_jarPath = Files.createFile(
			sidecarLibPath.resolve(RandomTestUtil.randomString() + ".jar"));

		_sidecarClassDataSharingArchive = new SidecarClassDataSharingArchive(
			_sidecarHomePath);
	}

	@After
	public void tearDown() {
		PathUtil.deleteDir(_sidecarHomePath);
	}

	@Test
	public void testCancelDump() throws Exception {
		Files.write(
			_sidecarHomePath.resolve("sidecar.classlist"),
			List.of("java/lang/Object", "java/lang/String"));

		_sidecarClassDataSharingArchive.dump(
			_jarPath.toString(), Collections.emptyList());

		Path dumpClassListPath = _sidecarHomePath.resolve(
			"sidecar.classlist.tmp");

		Assert.assertTrue(Files.exists(dumpClassListPath));

		_sidecarClassDataSharingArchive.cancelDump();

		Assert.assertFalse(Files.exists(dumpClassListPath));
	}

	@Test
	public void testDumpWhenClassListIsMissing() throws Exception {
		try (LogCapture logCapture = LoggerTestUtil.configureLog4JLogger(
				SidecarClassDataSharingArchive.class.getName(),
				LoggerTestUtil.WARN)) {

			_sidecarClassDataSharingArchive.dump(
				_jarPath.toString(), Collections.emptyList());

			List<LogEntry> logEntries = logCapture.getLogEntries();

			Assert.assertTrue(logEntries.isEmpty());
		}
	}

	@Test
	public void testDumpWhenSharedArchiveIsCurrent() throws Exception {
		_dump();

		_sidecarClassDataSharingArchive.dump(
			_jarPath.toString(), Collections.emptyList());

		Assert.assertFalse(
			Files.exists(_sidecarHomePath.resolve("sidecar.classlist.tmp")));
	}

	@Test
	public void testDumpWhenSharedArchiveIsMissing() throws Exception {
		_dump();

		Assert.assertTrue(
			Files.exists(_sidecarHomePath.resolve("sidecar.jsa")));
		Assert.assertFalse(
			Files.exists(_sidecarHomePath.resolve("sidecar.jsa.tmp")));
	}

	@Test
	public void testDumpWhenSharedArchiveIsStale() throws Exception {
		_dump();

		Path fingerprintPath = _sidecarHomePath.resolve(
			"sidecar.jsa.fingerprint");

		String fingerprint = Files.readString(fingerprintPath);

		FileTime fileTime = Files.getLastModifiedTime(_jarPath);

		Files.setLastModifiedTime(
			_jarPath, FileTime.fromMillis(fileTime.toMillis() - Time.DAY));

		_sidecarClassDataSharingArchive.dump(
			_jarPath.toString(), Collections.emptyList());

		IdempotentRetryAssert.retryAssert(
			30, TimeUnit.SECONDS, 100, TimeUnit.MILLISECONDS,
			() -> {
				Assert.assertNotEquals(
					fingerprint, Files.readString(fingerprintPath));

				return null;
			});
	}

	private void _dump() throws Exception {
		Files.write(
			_sidecarHomePath.resolve("sidecar.classlist"),
			List.of(
				"java/lang/Object", RandomTestUtil.randomString(4096),
				"java/lang/String", "java/util/ArrayList id:"));

		_sidecarClassDataSharingArchive.dump(
			_jarPath.toString(), Collections.emptyList());

		IdempotentRetryAssert.retryAssert(
			30, TimeUnit.SECONDS, 100, TimeUnit.MILLISECONDS,
			() -> {
				Assert.assertFalse(
					Files.exists(
						_sidecarHomePath.resolve("sidecar.classlist.tmp")));
				Assert.assertTrue(
					Files.exists(
						_sidecarHomePath.resolve("sidecar.jsa.fingerprint")));

				return null;
			});
	}

	private Path _jarPath;
	private SidecarClassDataSharingArchive _sidecarClassDataSharingArchive;
	private Path _sidecarHomePath;

}