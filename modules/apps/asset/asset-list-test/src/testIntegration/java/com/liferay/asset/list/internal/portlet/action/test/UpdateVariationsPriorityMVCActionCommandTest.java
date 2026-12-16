/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.asset.list.internal.portlet.action.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.model.AssetListEntrySegmentsEntryRel;
import com.liferay.asset.list.service.AssetListEntrySegmentsEntryRelLocalService;
import com.liferay.asset.list.test.util.AssetListTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.portlet.bridges.mvc.MVCActionCommand;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.test.ReflectionTestUtil;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.Sync;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.ActionRequest;
import jakarta.portlet.ActionResponse;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Yurena Cabrera
 */
@RunWith(Arquillian.class)
@Sync
public class UpdateVariationsPriorityMVCActionCommandTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testDoProcessAction() throws Exception {
		_testDoProcessActionWithoutUpdatePermission();
		_testDoProcessActionWithUpdatePermission();
	}

	private AssetListEntrySegmentsEntryRel _addAssetListEntrySegmentsEntryRel(
			AssetListEntry assetListEntry, Group group)
		throws Exception {

		return AssetListTestUtil.addAssetListEntrySegmentsEntryRel(
			group.getGroupId(), assetListEntry);
	}

	private int _getPriority(
			AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel)
		throws Exception {

		assetListEntrySegmentsEntryRel =
			_assetListEntrySegmentsEntryRelLocalService.
				getAssetListEntrySegmentsEntryRel(
					assetListEntrySegmentsEntryRel.
						getAssetListEntrySegmentsEntryRelId());

		return assetListEntrySegmentsEntryRel.getPriority();
	}

	private void _processAction(
			AssetListEntrySegmentsEntryRel... assetListEntrySegmentsEntryRels)
		throws Exception {

		String[] variationsPriority =
			new String[assetListEntrySegmentsEntryRels.length];

		for (int i = 0; i < variationsPriority.length; i++) {
			AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel =
				assetListEntrySegmentsEntryRels[i];

			variationsPriority[i] = String.valueOf(
				assetListEntrySegmentsEntryRel.
					getAssetListEntrySegmentsEntryRelId());
		}

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		mockLiferayPortletActionRequest.addParameter(
			"variationsPriority", variationsPriority);

		ReflectionTestUtil.invoke(
			_mvcActionCommand, "doProcessAction",
			new Class<?>[] {ActionRequest.class, ActionResponse.class},
			mockLiferayPortletActionRequest,
			new MockLiferayPortletActionResponse());
	}

	private void _testDoProcessActionWithUpdatePermission() throws Exception {
		Group group = GroupTestUtil.addGroup();

		AssetListEntry assetListEntry = AssetListTestUtil.addAssetListEntry(
			group.getGroupId());

		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel1 =
			_addAssetListEntrySegmentsEntryRel(assetListEntry, group);
		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel2 =
			_addAssetListEntrySegmentsEntryRel(assetListEntry, group);

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group))) {

			_processAction(
				assetListEntrySegmentsEntryRel2,
				assetListEntrySegmentsEntryRel1);
		}

		Assert.assertEquals(1, _getPriority(assetListEntrySegmentsEntryRel1));
		Assert.assertEquals(0, _getPriority(assetListEntrySegmentsEntryRel2));

		_groupLocalService.deleteGroup(group);
	}

	private void _testDoProcessActionWithoutUpdatePermission()
		throws Exception {

		Group group2 = GroupTestUtil.addGroup();

		AssetListEntry assetListEntry = AssetListTestUtil.addAssetListEntry(
			group2.getGroupId());

		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel1 =
			_addAssetListEntrySegmentsEntryRel(assetListEntry, group2);
		AssetListEntrySegmentsEntryRel assetListEntrySegmentsEntryRel2 =
			_addAssetListEntrySegmentsEntryRel(assetListEntry, group2);

		Group group1 = GroupTestUtil.addGroup();

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				UserTestUtil.addGroupAdminUser(group1))) {

			PrincipalException.MustHavePermission principalException =
				Assert.assertThrows(
					PrincipalException.MustHavePermission.class,
					() -> _processAction(
						assetListEntrySegmentsEntryRel2,
						assetListEntrySegmentsEntryRel1));

			Assert.assertArrayEquals(
				new String[] {ActionKeys.UPDATE}, principalException.actionId);
		}

		Assert.assertEquals(
			assetListEntrySegmentsEntryRel1.getPriority(),
			_getPriority(assetListEntrySegmentsEntryRel1));
		Assert.assertEquals(
			assetListEntrySegmentsEntryRel2.getPriority(),
			_getPriority(assetListEntrySegmentsEntryRel2));

		_groupLocalService.deleteGroup(group1);
		_groupLocalService.deleteGroup(group2);
	}

	@Inject
	private AssetListEntrySegmentsEntryRelLocalService
		_assetListEntrySegmentsEntryRelLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject(filter = "mvc.command.name=/asset_list/update_variations_priority")
	private MVCActionCommand _mvcActionCommand;

}