/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.search.experiences.web.internal.display.context;

import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderRequest;
import com.liferay.portal.kernel.test.portlet.MockLiferayPortletRenderResponse;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.PortalUtil;
import com.liferay.portal.kernel.util.Validator;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.Mockito;

/**
 * @author Eudaldo Alonso
 */
public class EditSXPBlueprintDisplayContextTest {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@Before
	public void setUp() {
		PortalUtil portalUtil = new PortalUtil();

		Portal portal = Mockito.mock(Portal.class);

		Mockito.when(
			portal.escapeRedirect(Mockito.anyString())
		).thenAnswer(
			invocation -> {
				String redirect = invocation.getArgument(0);

				if (Validator.isNotNull(redirect) && redirect.startsWith("/")) {
					return redirect;
				}

				return null;
			}
		);

		portalUtil.setPortal(portal);
	}

	@Test
	@TestInfo("LPD-118313")
	public void testGetRedirectWithExternalRedirect() {
		String redirect =
			"https://" + RandomTestUtil.randomString() + ".example";

		MockLiferayPortletRenderRequest mockLiferayPortletRenderRequest =
			new MockLiferayPortletRenderRequest();

		mockLiferayPortletRenderRequest.setParameter("redirect", redirect);

		EditSXPBlueprintDisplayContext editSXPBlueprintDisplayContext =
			new EditSXPBlueprintDisplayContext(
				null, mockLiferayPortletRenderRequest,
				new MockLiferayPortletRenderResponse());

		Assert.assertNotEquals(
			redirect, editSXPBlueprintDisplayContext.getRedirect());
	}

}