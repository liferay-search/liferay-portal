/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.tuning.synonyms.web.internal.portlet.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.ActionKeys;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.RoleLocalService;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.test.context.ContextUserReplace;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.theme.ThemeDisplay;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.WebKeys;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;

import jakarta.portlet.Portlet;
import jakarta.portlet.PortletException;

import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Filipe Oshiro
 */
@RunWith(Arquillian.class)
public class SynonymsPortletTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new LiferayIntegrationTestRule();

	@Test
	public void testProcessAction() throws Exception {
		Group group = GroupTestUtil.addGroup();

		User user = UserTestUtil.addGroupUser(
			group, RoleConstants.SITE_ADMINISTRATOR);

		Role role = RoleTestUtil.addRole(RoleConstants.TYPE_REGULAR);

		RoleTestUtil.addResourcePermission(
			role, _PORTLET_NAME, ResourceConstants.SCOPE_COMPANY,
			String.valueOf(TestPropsValues.getCompanyId()),
			ActionKeys.ACCESS_IN_CONTROL_PANEL);

		_userLocalService.addRoleUser(role.getRoleId(), user);

		PermissionChecker permissionChecker1 =
			PermissionCheckerFactoryUtil.create(user);

		Assert.assertTrue(
			permissionChecker1.hasPermission(
				0, _PORTLET_NAME, _PORTLET_NAME,
				ActionKeys.ACCESS_IN_CONTROL_PANEL));

		_userLocalService.deleteRoleUser(role.getRoleId(), user);

		PermissionChecker permissionChecker2 =
			PermissionCheckerFactoryUtil.create(user);

		Assert.assertFalse(
			permissionChecker2.hasPermission(
				0, _PORTLET_NAME, _PORTLET_NAME,
				ActionKeys.ACCESS_IN_CONTROL_PANEL));

		MockLiferayPortletActionRequest mockLiferayPortletActionRequest =
			new MockLiferayPortletActionRequest();

		ThemeDisplay themeDisplay = new ThemeDisplay();

		Layout layout = LayoutTestUtil.addTypePortletLayout(group);

		mockLiferayPortletActionRequest.setAttribute(WebKeys.LAYOUT, layout);

		themeDisplay.setLayout(layout);

		themeDisplay.setPermissionChecker(permissionChecker2);
		themeDisplay.setScopeGroupId(group.getGroupId());

		mockLiferayPortletActionRequest.setAttribute(
			WebKeys.THEME_DISPLAY, themeDisplay);

		Assert.assertEquals(
			group.getGroupId(),
			_portal.getScopeGroupId(mockLiferayPortletActionRequest));

		mockLiferayPortletActionRequest.setParameter(
			"javax.portlet.action", "/synonyms/edit_synonym_sets");

		try (ContextUserReplace contextUserReplace = new ContextUserReplace(
				user, permissionChecker2)) {

			PortletException portletException = Assert.assertThrows(
				PortletException.class,
				() -> _portlet.processAction(
					mockLiferayPortletActionRequest,
					new MockLiferayPortletActionResponse()));

			PrincipalException.MustHavePermission mustHavePermission =
				(PrincipalException.MustHavePermission)
					portletException.getCause();

			Assert.assertArrayEquals(
				new String[] {ActionKeys.ACCESS_IN_CONTROL_PANEL},
				mustHavePermission.actionId);
		}

		_roleLocalService.deleteRole(role);

		_userLocalService.deleteUser(user);

		_groupLocalService.deleteGroup(group);
	}

	private static final String _PORTLET_NAME =
		"com_liferay_portal_search_tuning_synonyms_web_internal_portlet_" +
			"SynonymsPortlet";

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private Portal _portal;

	@Inject(
		filter = "jakarta.portlet.name=com_liferay_portal_search_tuning_synonyms_web_internal_portlet_SynonymsPortlet"
	)
	private Portlet _portlet;

	@Inject
	private RoleLocalService _roleLocalService;

	@Inject
	private UserLocalService _userLocalService;

}