/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch8.internal.cluster;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.search.engine.adapter.SearchEngineAdapter;
import com.liferay.portal.search.engine.adapter.cluster.StatsClusterRequest;
import com.liferay.portal.search.engine.adapter.cluster.StatsClusterResponse;
import com.liferay.portal.search.engine.adapter.index.StatsIndexRequest;
import com.liferay.portal.search.engine.adapter.index.StatsIndexResponse;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.Collections;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Brian Wulbern
 */
public class ElasticsearchStatsInformationFactoryTest {

	@ClassRule
	public static LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Test
	public void testGetStatsInformationWithoutNodes() {
		SearchEngineAdapter searchEngineAdapter = Mockito.mock(
			SearchEngineAdapter.class);

		Mockito.when(
			searchEngineAdapter.execute(Mockito.any(StatsClusterRequest.class))
		).thenReturn(
			new StatsClusterResponse(0, null, StringPool.BLANK, 0)
		);

		Mockito.when(
			searchEngineAdapter.execute(Mockito.any(StatsIndexRequest.class))
		).thenReturn(
			new StatsIndexResponse(Collections.emptyMap(), 0)
		);

		ElasticsearchStatsInformationFactory
			elasticsearchStatsInformationFactory =
				new ElasticsearchStatsInformationFactory();

		ReflectionTestUtil.setFieldValue(
			elasticsearchStatsInformationFactory, "_searchEngineAdapter",
			searchEngineAdapter);

		Assert.assertNull(
			elasticsearchStatsInformationFactory.getStatsInformation());
	}

}