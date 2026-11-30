/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import {expect, mergeTests} from '@playwright/test';

import {dataApiHelpersTest} from '../../../../fixtures/dataApiHelpersTest';
import {featureFlagsTest} from '../../../../fixtures/featureFlagsTest';
import {loginTest} from '../../../../fixtures/loginTest';
import getRandomString from '../../../../utils/getRandomString';

export const test = mergeTests(
	dataApiHelpersTest,
	featureFlagsTest({
		'LPS-178052': {enabled: true},
	}),
	loginTest()
);

const PORTLET_ID =
	'com_liferay_search_experiences_web_internal_blueprint_admin_portlet_SXPBlueprintAdminPortlet';

test(
	'Edit element cancel link stays on the portal',
	{tag: '@LPD-118315'},
	async ({apiHelpers, page}) => {
		const sxpElement =
			await apiHelpers.searchExperiences.createSXPElement();

		const host = `${getRandomString()}.example.com`;

		const namespace = `_${PORTLET_ID}_`;

		const searchParams = new URLSearchParams({
			[`${namespace}mvcRenderCommandName`]:
				'/sxp_blueprint_admin/edit_sxp_element',
			[`${namespace}redirect`]: `https://${host}`,
			[`${namespace}sxpElementId`]: String(sxpElement.id),
			p_p_id: PORTLET_ID,
		});

		await page.goto(
			`/group/guest/~/control_panel/manage?${searchParams.toString()}`
		);

		const cancelLink = page.getByRole('link', {
			exact: true,
			name: 'Cancel',
		});

		await expect(cancelLink).toBeVisible();

		const href = await cancelLink.getAttribute('href');

		expect(href).not.toContain(host);

		expect(new URL(href!, page.url()).origin).toBe(
			new URL(page.url()).origin
		);
	}
);
