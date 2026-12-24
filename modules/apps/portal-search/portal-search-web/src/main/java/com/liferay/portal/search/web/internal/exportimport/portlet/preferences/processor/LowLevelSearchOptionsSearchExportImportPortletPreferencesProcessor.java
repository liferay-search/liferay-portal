/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.exportimport.portlet.preferences.processor;

import com.liferay.exportimport.kernel.lar.ExportImportThreadLocal;
import com.liferay.exportimport.kernel.lar.PortletDataContext;
import com.liferay.exportimport.kernel.lar.PortletDataException;
import com.liferay.exportimport.portlet.preferences.processor.ExportImportPortletPreferencesProcessor;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.search.web.internal.low.level.search.options.constants.LowLevelSearchOptionsPortletKeys;
import com.liferay.portal.search.web.internal.low.level.search.options.portlet.preferences.LowLevelSearchOptionsPortletPreferences;

import jakarta.portlet.PortletPreferences;
import jakarta.portlet.ReadOnlyException;

import org.osgi.service.component.annotations.Component;

/**
 * @author Selena Aungst
 */
@Component(
	property = "jakarta.portlet.name=" + LowLevelSearchOptionsPortletKeys.LOW_LEVEL_SEARCH_OPTIONS,
	service = ExportImportPortletPreferencesProcessor.class
)
public class LowLevelSearchOptionsSearchExportImportPortletPreferencesProcessor
	extends BaseSearchExportImportPortletPreferencesProcessor {

	@Override
	public void processImportPortletPreferences(
			long companyId, PortletPreferences portletPreferences,
			boolean staging)
		throws PortletDataException {

		_resetPortletPreferences(portletPreferences);
	}

	@Override
	public PortletPreferences processImportPortletPreferences(
			PortletDataContext portletDataContext,
			PortletPreferences portletPreferences)
		throws PortletDataException {

		_resetPortletPreferences(portletPreferences);

		return portletPreferences;
	}

	private void _resetPortletPreferences(PortletPreferences portletPreferences)
		throws PortletDataException {

		if (ExportImportThreadLocal.isStagingInProcess() &&
			!ExportImportThreadLocal.isStagingInProcessOnRemoteLive()) {

			return;
		}

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		if ((permissionChecker != null) && permissionChecker.isOmniadmin()) {
			return;
		}

		try {
			portletPreferences.reset(
				LowLevelSearchOptionsPortletPreferences.PREFERENCE_ATTRIBUTES);
			portletPreferences.reset(
				LowLevelSearchOptionsPortletPreferences.
					PREFERENCE_KEY_CONNECTION_ID);
			portletPreferences.reset(
				LowLevelSearchOptionsPortletPreferences.
					PREFERENCE_KEY_CONTRIBUTORS_TO_EXCLUDE);
			portletPreferences.reset(
				LowLevelSearchOptionsPortletPreferences.
					PREFERENCE_KEY_CONTRIBUTORS_TO_INCLUDE);
			portletPreferences.reset(
				LowLevelSearchOptionsPortletPreferences.
					PREFERENCE_KEY_FEDERATED_SEARCH_KEY);
			portletPreferences.reset(
				LowLevelSearchOptionsPortletPreferences.
					PREFERENCE_KEY_FIELDS_TO_RETURN);
			portletPreferences.reset(
				LowLevelSearchOptionsPortletPreferences.PREFERENCE_KEY_INDEXES);
		}
		catch (ReadOnlyException readOnlyException) {
			throw new PortletDataException(readOnlyException);
		}
	}

}