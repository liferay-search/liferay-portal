/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.seo.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.seo.provider.LayoutSetSEORobotsProvider;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.SetUtil;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.search.web.internal.category.facet.constants.CategoryFacetPortletKeys;
import com.liferay.portal.search.web.internal.custom.facet.constants.CustomFacetPortletKeys;
import com.liferay.portal.search.web.internal.custom.filter.constants.CustomFilterPortletKeys;
import com.liferay.portal.search.web.internal.folder.facet.constants.FolderFacetPortletKeys;
import com.liferay.portal.search.web.internal.modified.facet.constants.ModifiedFacetPortletKeys;
import com.liferay.portal.search.web.internal.site.facet.constants.SiteFacetPortletKeys;
import com.liferay.portal.search.web.internal.sort.constants.SortPortletKeys;
import com.liferay.portal.search.web.internal.tag.facet.constants.TagFacetPortletKeys;
import com.liferay.portal.search.web.internal.type.facet.constants.TypeFacetPortletKeys;
import com.liferay.portal.search.web.internal.user.facet.constants.UserFacetPortletKeys;
import com.liferay.portal.test.rule.FeatureFlag;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import java.util.Map;
import java.util.Set;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Joshua Cords
 */
@FeatureFlag("LPD-71164")
@RunWith(Arquillian.class)
public class PortletLayoutSetSEORobotsContributorTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_group = GroupTestUtil.addGroup();

		_group = GroupTestUtil.updateDisplaySettings(
			_group.getGroupId(),
			SetUtil.fromArray(LocaleUtil.SPAIN, LocaleUtil.US), LocaleUtil.US);

		_layout = LayoutTestUtil.addTypePortletLayout(
			_group.getGroupId(), false,
			HashMapBuilder.put(
				LocaleUtil.SPAIN, RandomTestUtil.randomString()
			).put(
				LocaleUtil.US, RandomTestUtil.randomString()
			).build(),
			HashMapBuilder.put(
				LocaleUtil.SPAIN, "/buscar"
			).put(
				LocaleUtil.US, "/search"
			).build());
	}

	@Test
	public void testContributeDisallowURLEntries() throws Exception {
		_testContributeDisallowURLEntries(
			"category", CategoryFacetPortletKeys.CATEGORY_FACET);
		_testContributeDisallowURLEntries(
			"customFacet", CustomFacetPortletKeys.CUSTOM_FACET,
			"aggregationField", "customFacet");
		_testContributeDisallowURLEntries(
			"customFilter", CustomFilterPortletKeys.CUSTOM_FILTER,
			"filterField", "customFilter");
		_testContributeDisallowURLEntries(
			"folder", FolderFacetPortletKeys.FOLDER_FACET);
		_testContributeDisallowURLEntries(
			"modified", ModifiedFacetPortletKeys.MODIFIED_FACET);
		_testContributeDisallowURLEntries(
			"site", SiteFacetPortletKeys.SITE_FACET);
		_testContributeDisallowURLEntries("sort", SortPortletKeys.SORT);
		_testContributeDisallowURLEntries("tag", TagFacetPortletKeys.TAG_FACET);
		_testContributeDisallowURLEntries(
			"type", TypeFacetPortletKeys.TYPE_FACET);
		_testContributeDisallowURLEntries(
			"user", UserFacetPortletKeys.USER_FACET);
	}

	@Test
	public void testContributeDisallowURLEntriesPrivateLayout()
		throws Exception {

		_testContributeDisallowURLEntriesPrivateLayout(_group, "/group");

		_user = UserTestUtil.addUser();

		_testContributeDisallowURLEntriesPrivateLayout(
			_user.getGroup(), "/user");
	}

	private void _assertDisallowURLEntries(
		String friendlyURL, Set<String> lines, String parameterName) {

		Assert.assertTrue(
			lines.contains(
				StringBundler.concat(
					"Disallow: ", friendlyURL, "*&", parameterName, "=")));
		Assert.assertTrue(
			lines.contains(
				StringBundler.concat(
					"Disallow: ", friendlyURL, "*?", parameterName, "=")));
	}

	private void _testContributeDisallowURLEntries(
			String parameterName, String portletId, String... preferences)
		throws Exception {

		Map<String, String[]> preferenceMap = HashMapBuilder.put(
			"webCrawlerIndexingEnabled", new String[] {"false"}
		).build();

		for (int i = 0; i < preferences.length; i += 2) {
			preferenceMap.put(
				preferences[i], new String[] {preferences[i + 1]});
		}

		LayoutTestUtil.addPortletToLayout(_layout, portletId, preferenceMap);

		Set<String> lines = SetUtil.fromArray(
			StringUtil.splitLines(
				_layoutSetSEORobotsProvider.getRobotsContributions(
					_layout.getLayoutSet())));

		String groupFriendlyURL = "/web" + _group.getFriendlyURL();

		_assertDisallowURLEntries("/buscar", lines, parameterName);
		_assertDisallowURLEntries(
			"/en" + groupFriendlyURL + "/search", lines, parameterName);
		_assertDisallowURLEntries("/en/search", lines, parameterName);
		_assertDisallowURLEntries(
			"/es" + groupFriendlyURL + "/buscar", lines, parameterName);
		_assertDisallowURLEntries("/es/buscar", lines, parameterName);
		_assertDisallowURLEntries("/search", lines, parameterName);
		_assertDisallowURLEntries(
			groupFriendlyURL + "/buscar", lines, parameterName);
		_assertDisallowURLEntries(
			groupFriendlyURL + "/search", lines, parameterName);
	}

	private void _testContributeDisallowURLEntriesPrivateLayout(
			Group group, String servletMapping)
		throws Exception {

		Layout layout = LayoutTestUtil.addTypePortletLayout(
			group.getGroupId(), true);

		LayoutTestUtil.addPortletToLayout(
			layout, TypeFacetPortletKeys.TYPE_FACET,
			HashMapBuilder.put(
				"webCrawlerIndexingEnabled", new String[] {"false"}
			).build());

		Set<String> lines = SetUtil.fromArray(
			StringUtil.splitLines(
				_layoutSetSEORobotsProvider.getRobotsContributions(
					layout.getLayoutSet())));

		String friendlyURL = layout.getFriendlyURL();

		_assertDisallowURLEntries("/en" + friendlyURL, lines, "type");
		_assertDisallowURLEntries(friendlyURL, lines, "type");

		String groupLayoutFriendlyURL =
			servletMapping + group.getFriendlyURL() + friendlyURL;

		_assertDisallowURLEntries(
			"/en" + groupLayoutFriendlyURL, lines, "type");
		_assertDisallowURLEntries(groupLayoutFriendlyURL, lines, "type");
	}

	@DeleteAfterTestRun
	private Group _group;

	private Layout _layout;

	@Inject
	private LayoutSetSEORobotsProvider _layoutSetSEORobotsProvider;

	@DeleteAfterTestRun
	private User _user;

}