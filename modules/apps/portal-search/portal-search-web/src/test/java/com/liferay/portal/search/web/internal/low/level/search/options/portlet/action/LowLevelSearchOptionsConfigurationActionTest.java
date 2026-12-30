/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.low.level.search.options.portlet.action;

import com.liferay.portal.kernel.security.auth.PrincipalException;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletActionResponse;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.After;
import org.junit.Assert;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Joshua Cords
 */
public class LowLevelSearchOptionsConfigurationActionTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@After
	public void tearDown() {
		PermissionThreadLocal.setPermissionChecker(null);
	}

	@Test
	public void testProcessAction() throws Exception {
		_testProcessAction(true);
		_testProcessAction(false);
	}

	private void _setUpPermissionChecker(boolean omniadmin) {
		PermissionChecker permissionChecker = Mockito.mock(
			PermissionChecker.class);

		Mockito.doReturn(
			omniadmin
		).when(
			permissionChecker
		).isOmniadmin();

		PermissionThreadLocal.setPermissionChecker(permissionChecker);
	}

	private void _testProcessAction(boolean omniadmin) throws Exception {
		_setUpPermissionChecker(omniadmin);

		LowLevelSearchOptionsConfigurationAction
			lowLevelSearchOptionsConfigurationAction =
				new LowLevelSearchOptionsConfigurationAction();

		try {
			lowLevelSearchOptionsConfigurationAction.processAction(
				null, new MockLiferayPortletActionRequest(),
				new MockLiferayPortletActionResponse());

			Assert.assertTrue(omniadmin);
		}
		catch (PrincipalException.MustBeOmniadmin principalException) {
			Assert.assertFalse(omniadmin);
		}
	}

}