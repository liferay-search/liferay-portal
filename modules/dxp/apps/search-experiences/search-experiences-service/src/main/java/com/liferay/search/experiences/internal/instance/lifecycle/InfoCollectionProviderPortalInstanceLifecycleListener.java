/**
 * SPDX-FileCopyrightText: (c) 2027 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.search.experiences.internal.instance.lifecycle;

import com.liferay.asset.list.model.AssetListEntryUsageTable;
import com.liferay.fragment.model.FragmentCompositionTable;
import com.liferay.fragment.model.FragmentEntryLinkTable;
import com.liferay.layout.content.model.LayoutContentVersionTable;
import com.liferay.layout.page.template.model.LayoutPageTemplateStructureRelTable;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.dao.orm.common.SQLTransformer;
import com.liferay.portal.instance.lifecycle.BasePortalInstanceLifecycleListener;
import com.liferay.portal.instance.lifecycle.EveryNodeEveryStartup;
import com.liferay.portal.instance.lifecycle.PortalInstanceLifecycleListener;
import com.liferay.portal.kernel.dao.jdbc.CurrentConnection;
import com.liferay.portal.kernel.instance.PortalInstancePool;
import com.liferay.portal.kernel.model.Company;
import com.liferay.portal.kernel.model.ModelListener;
import com.liferay.portal.kernel.model.PortletPreferenceValueTable;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.InfrastructureUtil;
import com.liferay.portal.kernel.util.PropsValues;
import com.liferay.portal.util.PortalInstances;
import com.liferay.search.experiences.internal.info.collection.provider.AssetEntrySXPBlueprintInfoCollectionProvider;
import com.liferay.search.experiences.internal.info.collection.provider.SXPBlueprintInfoCollectionProvider;
import com.liferay.search.experiences.internal.model.listener.InfoCollectionProviderSXPBlueprintModelListener;
import com.liferay.search.experiences.model.SXPBlueprint;
import com.liferay.search.experiences.service.SXPBlueprintLocalService;

import java.sql.Connection;
import java.sql.PreparedStatement;

import java.util.Map;

import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Reference;

/**
 * @author Jorge Avalos
 */
@Component(enabled = false, service = PortalInstanceLifecycleListener.class)
public class InfoCollectionProviderPortalInstanceLifecycleListener
	extends BasePortalInstanceLifecycleListener
	implements EveryNodeEveryStartup {

	@Override
	public void portalInstancePreregistered(Company company) throws Exception {
		if (!PropsValues.DATABASE_PARTITION_ENABLED ||
			!PortalInstances.isCompanyInCopyProcess() ||
			(company.getCompanyId() ==
				PortalInstancePool.getDefaultCompanyId())) {

			return;
		}

		_replaceInfoCollectionProviderKeys(
			_currentConnection.getConnection(
				InfrastructureUtil.getDataSource()),
			PortalInstances.getCopyInProcessCompanyId(),
			company.getCompanyId());
	}

	@Override
	public void portalInstanceRegistered(Company company) {
		for (SXPBlueprint sxpBlueprint :
				_sxpBlueprintLocalService.getSXPBlueprints(
					company.getCompanyId())) {

			_modelListener.onAfterCreate(sxpBlueprint);
		}
	}

	@Override
	public void portalInstanceUnregistered(Company company) {
		InfoCollectionProviderSXPBlueprintModelListener
			infoCollectionProviderSXPBlueprintModelListener =
				(InfoCollectionProviderSXPBlueprintModelListener)_modelListener;

		infoCollectionProviderSXPBlueprintModelListener.
			unregisterServiceRegistrations(company.getCompanyId());
	}

	private String _getUpdateSQL(String columnName, String tableName) {
		return StringBundler.concat(
			"update ", tableName, " set ", columnName, " = replace(replace(",
			columnName, ", ?, ?), ?, ?) where ", columnName, " like ?");
	}

	private void _replaceInfoCollectionProviderKeys(
			Connection connection, long fromCompanyId, long toCompanyId)
		throws Exception {

		String assetEntryClassName =
			AssetEntrySXPBlueprintInfoCollectionProvider.class.getName();

		String assetEntryFromKey = SXPBlueprintInfoCollectionProvider.getKey(
			assetEntryClassName, fromCompanyId, StringPool.BLANK);
		String assetEntryToKey = SXPBlueprintInfoCollectionProvider.getKey(
			assetEntryClassName, toCompanyId, StringPool.BLANK);

		String sxpBlueprintClassName = SXPBlueprint.class.getName();

		String sxpBlueprintFromKey = SXPBlueprintInfoCollectionProvider.getKey(
			sxpBlueprintClassName, fromCompanyId, StringPool.BLANK);
		String sxpBlueprintToKey = SXPBlueprintInfoCollectionProvider.getKey(
			sxpBlueprintClassName, toCompanyId, StringPool.BLANK);

		for (Map.Entry<String, String> entry : _columnNames.entrySet()) {
			try (PreparedStatement preparedStatement =
					connection.prepareStatement(
						SQLTransformer.transform(
							_getUpdateSQL(entry.getValue(), entry.getKey())))) {

				preparedStatement.setString(1, assetEntryFromKey);
				preparedStatement.setString(2, assetEntryToKey);
				preparedStatement.setString(3, sxpBlueprintFromKey);
				preparedStatement.setString(4, sxpBlueprintToKey);
				preparedStatement.setString(
					5, StringBundler.concat("%_", fromCompanyId, "_%"));

				preparedStatement.executeUpdate();
			}
		}
	}

	private final Map<String, String> _columnNames = HashMapBuilder.put(
		AssetListEntryUsageTable.INSTANCE.getTableName(),
		AssetListEntryUsageTable.INSTANCE.key.getName()
	).put(
		FragmentCompositionTable.INSTANCE.getTableName(),
		FragmentCompositionTable.INSTANCE.data.getName()
	).put(
		FragmentEntryLinkTable.INSTANCE.getTableName(),
		FragmentEntryLinkTable.INSTANCE.editableValues.getName()
	).put(
		LayoutContentVersionTable.INSTANCE.getTableName(),
		LayoutContentVersionTable.INSTANCE.data.getName()
	).put(
		LayoutPageTemplateStructureRelTable.INSTANCE.getTableName(),
		LayoutPageTemplateStructureRelTable.INSTANCE.data.getName()
	).put(
		PortletPreferenceValueTable.INSTANCE.getTableName(),
		PortletPreferenceValueTable.INSTANCE.smallValue.getName()
	).build();

	@Reference
	private CurrentConnection _currentConnection;

	@Reference(
		target = "(component.name=com.liferay.search.experiences.internal.model.listener.InfoCollectionProviderSXPBlueprintModelListener)"
	)
	private ModelListener<SXPBlueprint> _modelListener;

	@Reference
	private SXPBlueprintLocalService _sxpBlueprintLocalService;

}