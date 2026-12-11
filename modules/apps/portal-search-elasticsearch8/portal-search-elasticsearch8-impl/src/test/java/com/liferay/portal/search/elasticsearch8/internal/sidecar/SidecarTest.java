/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.sidecar;

import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.MapUtil;
import com.liferay.portal.search.elasticsearch8.internal.connection.ElasticsearchConnectionFixture;
import com.liferay.portal.search.test.util.IdempotentRetryAssert;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.nio.file.Files;
import java.nio.file.Path;

import java.util.concurrent.TimeUnit;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

/**
 * @author Selena Aungst
 */
public class SidecarTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testStart() throws Exception {
		Path sidecarHomePath = Path.of("tmp/sidecar-elasticsearch");

		Path sharedArchivePath = sidecarHomePath.resolve("sidecar.jsa");

		Files.deleteIfExists(sharedArchivePath);

		ElasticsearchConnectionFixture elasticsearchConnectionFixture =
			ElasticsearchConnectionFixture.builder(
			).clusterName(
				SidecarTest.class.getSimpleName()
			).build();

		try {
			elasticsearchConnectionFixture.createNode();

			IdempotentRetryAssert.retryAssert(
				2, TimeUnit.MINUTES, 1, TimeUnit.SECONDS,
				() -> {
					Assert.assertTrue(Files.exists(sharedArchivePath));

					return null;
				});
		}
		finally {
			elasticsearchConnectionFixture.destroyNode();
		}

		ElasticsearchConnectionFixture
			sharedArchiveElasticsearchConnectionFixture =
				ElasticsearchConnectionFixture.builder(
				).clusterName(
					SidecarTest.class.getSimpleName()
				).elasticsearchConfigurationProperties(
					HashMapBuilder.<String, Object>put(
						"sidecarJVMOptions",
						() -> {
							String sidecarJVMOptions = MapUtil.getString(
								elasticsearchConnectionFixture.
									getElasticsearchConfigurationProperties(),
								"sidecarJVMOptions");

							return sidecarJVMOptions + "|-Xshare:on";
						}
					).build()
				).build();

		try {
			sharedArchiveElasticsearchConnectionFixture.createNode();

			Assert.assertFalse(
				Files.exists(sidecarHomePath.resolve("sidecar.classlist.tmp")));
		}
		finally {
			sharedArchiveElasticsearchConnectionFixture.destroyNode();
		}
	}

}