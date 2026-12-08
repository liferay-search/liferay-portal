/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.sidecar;

import com.liferay.petra.concurrent.NoticeableFuture;
import com.liferay.petra.function.transform.TransformUtil;
import com.liferay.petra.process.LoggingOutputProcessor;
import com.liferay.petra.process.ProcessException;
import com.liferay.petra.process.ProcessUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.OSDetector;
import com.liferay.portal.kernel.util.StringUtil;

import java.io.File;
import java.io.IOException;

import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;

/**
 * @author Selena Aungst
 */
public class SidecarClassDataSharingArchive {

	public SidecarClassDataSharingArchive(Path sidecarHomePath) {
		_classListPath = sidecarHomePath.resolve("sidecar.classlist");
		_dumpClassListPath = sidecarHomePath.resolve("sidecar.classlist.tmp");
		_dumpSharedArchivePath = sidecarHomePath.resolve("sidecar.jsa.tmp");
		_sharedArchiveFingerprintPath = sidecarHomePath.resolve(
			"sidecar.jsa.fingerprint");
		_sharedArchivePath = sidecarHomePath.resolve("sidecar.jsa");
		_sidecarLibPath = sidecarHomePath.resolve("lib");
	}

	public void cancelDump() {
		if (_noticeableFuture != null) {
			_noticeableFuture.cancel(true);

			_noticeableFuture = null;
		}
	}

	public void dump(String bootstrapClassPath, List<String> moduleArguments) {
		if (!Files.exists(_classListPath)) {
			return;
		}

		try {
			String fingerprint = _getFingerprint(bootstrapClassPath);

			if (!_isStale(fingerprint)) {
				return;
			}

			List<String> lines = Files.readAllLines(_classListPath);

			if (!lines.isEmpty()) {
				lines.removeLast();
			}

			lines.removeIf(
				line -> line.length() >= _CLASS_LIST_LINE_LENGTH_LIMIT);

			Files.write(_dumpClassListPath, lines);

			List<String> arguments = new ArrayList<>();

			if (!OSDetector.isWindows()) {
				arguments.add("nice");
				arguments.add("-n");
				arguments.add("19");
			}

			arguments.add(System.getProperty("java.home") + "/bin/java");
			arguments.add("-cp");
			arguments.add(bootstrapClassPath);
			arguments.addAll(moduleArguments);
			arguments.add("-Xshare:dump");
			arguments.add("-XX:SharedArchiveFile=" + _dumpSharedArchivePath);
			arguments.add("-XX:SharedClassListFile=" + _dumpClassListPath);

			Queue<String> outputLines = new ConcurrentLinkedQueue<>();

			_noticeableFuture = ProcessUtil.execute(
				new LoggingOutputProcessor(
					(stdErr, line) -> outputLines.add(line)),
				arguments);

			_noticeableFuture.addFutureListener(
				future -> _moveSharedArchive(fingerprint, future, outputLines));
		}
		catch (IOException | ProcessException exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to create the sidecar Elasticsearch class data " +
						"sharing archive " + _sharedArchivePath,
					exception);
			}

			_deleteDumpFiles();
		}
	}

	public List<String> getJVMArguments() {
		return List.of(
			"-XX:DumpLoadedClassList=" + _classListPath,
			"-XX:SharedArchiveFile=" + _sharedArchivePath);
	}

	private void _deleteDumpFiles() {
		try {
			Files.deleteIfExists(_dumpClassListPath);
			Files.deleteIfExists(_dumpSharedArchivePath);
		}
		catch (IOException ioException) {
			if (_log.isDebugEnabled()) {
				_log.debug(ioException);
			}
		}
	}

	private String _getFingerprint(String bootstrapClassPath)
		throws IOException {

		List<Path> paths = TransformUtil.transformToList(
			StringUtil.split(bootstrapClassPath, File.pathSeparatorChar),
			pathString -> Path.of(pathString));

		paths.add(Path.of(System.getProperty("java.home"), "lib", "modules"));

		try (DirectoryStream<Path> directoryStream = Files.newDirectoryStream(
				_sidecarLibPath)) {

			directoryStream.forEach(paths::add);
		}

		Collections.sort(paths);

		StringBundler sb = new StringBundler((paths.size() * 6) + 2);

		sb.append(System.getProperty("java.vm.version"));
		sb.append(StringPool.NEW_LINE);

		for (Path path : paths) {
			if (!Files.exists(path)) {
				continue;
			}

			FileTime fileTime = Files.getLastModifiedTime(path);

			sb.append(path);
			sb.append(StringPool.SPACE);
			sb.append(Files.size(path));
			sb.append(StringPool.SPACE);
			sb.append(fileTime.toMillis());
			sb.append(StringPool.NEW_LINE);
		}

		return sb.toString();
	}

	private boolean _isStale(String fingerprint) throws IOException {
		if (!Files.exists(_sharedArchivePath) ||
			!Files.exists(_sharedArchiveFingerprintPath)) {

			return true;
		}

		return !fingerprint.equals(
			Files.readString(_sharedArchiveFingerprintPath));
	}

	private void _moveSharedArchive(
		String fingerprint, Future<Map.Entry<Void, Void>> future,
		Queue<String> outputLines) {

		try {
			if (future.isCancelled()) {
				return;
			}

			future.get();

			File sharedArchiveFile = _sharedArchivePath.toFile();

			// The JVM creates the archive as read only, and Windows does not
			// allow Files.move to replace a read only file

			sharedArchiveFile.setWritable(true);

			Files.move(
				_dumpSharedArchivePath, _sharedArchivePath,
				StandardCopyOption.REPLACE_EXISTING);

			Files.writeString(_sharedArchiveFingerprintPath, fingerprint);
		}
		catch (ExecutionException executionException) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					StringBundler.concat(
						"Unable to create the sidecar Elasticsearch class ",
						"data sharing archive ", _sharedArchivePath, ": ",
						StringUtil.merge(outputLines, StringPool.NEW_LINE)),
					executionException);
			}
		}
		catch (Exception exception) {
			if (_log.isWarnEnabled()) {
				_log.warn(
					"Unable to move the sidecar Elasticsearch class data " +
						"sharing archive to " + _sharedArchivePath,
					exception);
			}
		}
		finally {
			_deleteDumpFiles();
		}
	}

	private static final int _CLASS_LIST_LINE_LENGTH_LIMIT = 4096;

	private static final Log _log = LogFactoryUtil.getLog(
		SidecarClassDataSharingArchive.class);

	private final Path _classListPath;
	private final Path _dumpClassListPath;
	private final Path _dumpSharedArchivePath;
	private NoticeableFuture<Map.Entry<Void, Void>> _noticeableFuture;
	private final Path _sharedArchiveFingerprintPath;
	private final Path _sharedArchivePath;
	private final Path _sidecarLibPath;

}