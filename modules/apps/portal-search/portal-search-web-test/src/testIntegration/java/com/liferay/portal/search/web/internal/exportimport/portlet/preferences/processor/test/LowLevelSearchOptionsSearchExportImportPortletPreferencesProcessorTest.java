/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.exportimport.portlet.preferences.processor.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.portlet.preferences.processor.ExportImportPortletPreferencesProcessor;
import com.liferay.layout.importer.PortletPreferencesPortletConfigurationImporter;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletIdCodec;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.PortletKeys;
import com.liferay.portal.search.test.util.exportimport.BaseExportImportPortletPreferencesProcessorTestCase;
import com.liferay.portal.search.web.internal.low.level.search.options.constants.LowLevelSearchOptionsPortletKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.PortletPreferences;

import java.util.Map;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Selena Aungst
 */
@RunWith(Arquillian.class)
public class
	LowLevelSearchOptionsSearchExportImportPortletPreferencesProcessorTest
		extends BaseExportImportPortletPreferencesProcessorTestCase {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();
	}

	@After
	public void tearDown() throws Exception {
		ExportImportThreadLocal.setPortletStagingInProcess(false);
		ExportImportThreadLocal.setStagingInProcessOnRemoteLive(false);

		UserTestUtil.setUser(TestPropsValues.getUser());
	}

	@Test
	@TestInfo("LPD-122689")
	public void testImportPortletConfiguration() throws Exception {
		UserTestUtil.setUser(UserTestUtil.addGroupAdminUser(_group));

		_assertImportPortletConfiguration(false);

		ExportImportThreadLocal.setPortletStagingInProcess(true);

		_assertImportPortletConfiguration(true);

		ExportImportThreadLocal.setStagingInProcessOnRemoteLive(true);

		_assertImportPortletConfiguration(false);

		ExportImportThreadLocal.setPortletStagingInProcess(false);
		ExportImportThreadLocal.setStagingInProcessOnRemoteLive(false);

		UserTestUtil.setUser(TestPropsValues.getUser());

		_assertImportPortletConfiguration(true);
	}

	@Override
	protected ExportImportPortletPreferencesProcessor
		getExportImportPortletPreferencesProcessor() {

		return _exportImportPortletPreferencesProcessor;
	}

	private void _assertImportPortletConfiguration(boolean imported)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(_group);

		String portletId = PortletIdCodec.encode(
			LowLevelSearchOptionsPortletKeys.LOW_LEVEL_SEARCH_OPTIONS,
			RandomTestUtil.randomString());

		Map<String, Object> portletConfiguration =
			HashMapBuilder.<String, Object>put(
				"attributes", RandomTestUtil.randomString()
			).put(
				"connectionId", RandomTestUtil.randomString()
			).put(
				"contributorsToExclude", RandomTestUtil.randomString()
			).put(
				"contributorsToInclude", RandomTestUtil.randomString()
			).put(
				"federatedSearchKey", RandomTestUtil.randomString()
			).put(
				"fieldsToReturn", RandomTestUtil.randomString()
			).put(
				"indexes", RandomTestUtil.randomString()
			).build();

		_portletPreferencesPortletConfigurationImporter.
			importPortletConfiguration(
				layout.getPlid(), portletId, portletConfiguration);

		PortletPreferences portletPreferences =
			_portletPreferencesLocalService.getStrictPreferences(
				layout.getCompanyId(), PortletKeys.PREFS_OWNER_ID_DEFAULT,
				PortletKeys.PREFS_OWNER_TYPE_LAYOUT, layout.getPlid(),
				portletId);

		for (Map.Entry<String, Object> entry :
				portletConfiguration.entrySet()) {

			Object value = null;

			if (imported) {
				value = entry.getValue();
			}

			Assert.assertEquals(
				value, portletPreferences.getValue(entry.getKey(), null));
		}
	}

	@Inject(
		filter = "jakarta.portlet.name=" + LowLevelSearchOptionsPortletKeys.LOW_LEVEL_SEARCH_OPTIONS
	)
	private ExportImportPortletPreferencesProcessor
		_exportImportPortletPreferencesProcessor;

	@DeleteAfterTestRun
	private Group _group;

	@Inject
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@Inject
	private PortletPreferencesPortletConfigurationImporter
		_portletPreferencesPortletConfigurationImporter;

}