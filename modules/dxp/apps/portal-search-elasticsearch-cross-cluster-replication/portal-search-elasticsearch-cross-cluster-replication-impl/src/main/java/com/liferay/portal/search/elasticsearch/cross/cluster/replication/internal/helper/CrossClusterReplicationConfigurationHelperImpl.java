/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.elasticsearch.cross.cluster.replication.internal.helper;

import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.petra.string.StringUtil;
import com.liferay.portal.configuration.metatype.bnd.util.ConfigurableUtil;
import com.liferay.portal.kernel.log.Log;
import com.liferay.portal.kernel.log.LogFactoryUtil;
import com.liferay.portal.kernel.util.GetterUtil;
import com.liferay.portal.search.ccr.CrossClusterReplicationConfigurationHelper;
import com.liferay.portal.search.elasticsearch.cross.cluster.replication.internal.configuration.CrossClusterReplicationConfiguration;

import java.net.InetAddress;
import java.net.UnknownHostException;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.osgi.service.component.annotations.Activate;
import org.osgi.service.component.annotations.Component;
import org.osgi.service.component.annotations.Modified;

/**
 * @author Bryan Engler
 */
@Component(
	configurationPid = "com.liferay.portal.search.elasticsearch.cross.cluster.replication.internal.configuration.CrossClusterReplicationConfiguration",
	enabled = false, service = CrossClusterReplicationConfigurationHelper.class
)
public class CrossClusterReplicationConfigurationHelperImpl
	implements CrossClusterReplicationConfigurationHelper {

	@Override
	public String getLocalClusterConnectionId(
		InetAddress inetAddress, int port) {

		String connectionId = _localClusterConnectionIds.computeIfAbsent(
			inetAddress.getHostAddress() + StringPool.COLON + port,
			key -> _getLocalClusterConnectionId(inetAddress, port));

		if (connectionId.isEmpty()) {
			return null;
		}

		return connectionId;
	}

	@Override
	public List<String> getLocalClusterConnectionIds() {
		List<String> connectionIds = new ArrayList<>();

		String[] localClusterConnectionConfigurations =
			_crossClusterReplicationConfiguration.
				ccrLocalClusterConnectionConfigurations();

		for (String localClusterConnectionConfiguration :
				localClusterConnectionConfigurations) {

			List<String> localClusterConnectionConfigurationParts =
				StringUtil.split(localClusterConnectionConfiguration);

			connectionIds.add(localClusterConnectionConfigurationParts.get(1));
		}

		return connectionIds;
	}

	@Override
	public Map<String, String> getLocalClusterConnectionIdsMap() {
		Map<String, String> connectionIds = new HashMap<>();

		String[] localClusterConnectionConfigurations =
			_crossClusterReplicationConfiguration.
				ccrLocalClusterConnectionConfigurations();

		for (String localClusterConnectionConfiguration :
				localClusterConnectionConfigurations) {

			List<String> localClusterConnectionConfigurationParts =
				StringUtil.split(localClusterConnectionConfiguration);

			String hostName = localClusterConnectionConfigurationParts.get(0);
			String connectionId = localClusterConnectionConfigurationParts.get(
				1);

			connectionIds.put(hostName, connectionId);
		}

		return connectionIds;
	}

	@Override
	public boolean isCrossClusterReplicationEnabled() {
		return _crossClusterReplicationConfiguration.ccrEnabled();
	}

	@Activate
	@Modified
	protected void activate(Map<String, Object> properties) {
		_crossClusterReplicationConfiguration =
			ConfigurableUtil.createConfigurable(
				CrossClusterReplicationConfiguration.class, properties);

		_localClusterConnectionIds.clear();
	}

	private String _getLocalClusterConnectionId(
		InetAddress inetAddress, int port) {

		String[] localClusterConnectionConfigurations =
			_crossClusterReplicationConfiguration.
				ccrLocalClusterConnectionConfigurations();

		for (String localClusterConnectionConfiguration :
				localClusterConnectionConfigurations) {

			List<String> localClusterConnectionConfigurationParts =
				StringUtil.split(localClusterConnectionConfiguration);

			String hostNameAndPort =
				localClusterConnectionConfigurationParts.get(0);

			int index = hostNameAndPort.lastIndexOf(StringPool.COLON);

			if ((index == -1) ||
				(GetterUtil.getInteger(hostNameAndPort.substring(index + 1)) !=
					port)) {

				continue;
			}

			String hostName = hostNameAndPort.substring(0, index);

			if (hostName.equals(inetAddress.getHostName()) ||
				_hasInetAddress(hostName, inetAddress)) {

				return localClusterConnectionConfigurationParts.get(1);
			}
		}

		if (_log.isWarnEnabled()) {
			_log.warn(
				StringBundler.concat(
					"No local cluster connection is configured for ",
					inetAddress.getHostName(), StringPool.COLON, port, " (",
					inetAddress.getHostAddress(), StringPool.COLON, port,
					"). Read operations will use the remote cluster."));
		}

		return StringPool.BLANK;
	}

	private boolean _hasInetAddress(String hostName, InetAddress inetAddress) {
		try {
			for (InetAddress hostInetAddress :
					InetAddress.getAllByName(hostName)) {

				if (hostInetAddress.equals(inetAddress)) {
					return true;
				}
			}
		}
		catch (UnknownHostException unknownHostException) {
			if (_log.isDebugEnabled()) {
				_log.debug(unknownHostException);
			}
		}

		return false;
	}

	private static final Log _log = LogFactoryUtil.getLog(
		CrossClusterReplicationConfigurationHelperImpl.class);

	private volatile CrossClusterReplicationConfiguration
		_crossClusterReplicationConfiguration;
	private final Map<String, String> _localClusterConnectionIds =
		new ConcurrentHashMap<>();

}