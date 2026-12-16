/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.portal.search.web.internal.facet.display.context;

import com.liferay.petra.string.StringPool;
import com.liferay.portal.configuration.module.configuration.ConfigurationProviderUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.search.facet.collector.TermCollector;
import com.liferay.portal.kernel.service.UserLocalService;
import com.liferay.portal.kernel.service.permission.UserPermissionUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.search.web.internal.BaseFacetDisplayContextTestCase;
import com.liferay.portal.search.web.internal.facet.display.context.builder.UserSearchFacetDisplayContextBuilder;
import com.liferay.portal.search.web.internal.user.facet.configuration.UserFacetPortletInstanceConfiguration;
import com.liferay.portal.test.rule.LiferayUnitTestRule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.AfterClass;
import org.junit.Assert;
import org.junit.Before;
import org.junit.BeforeClass;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;

import org.mockito.MockedStatic;
import org.mockito.Mockito;

/**
 * @author Lino Alves
 */
public class UserSearchFacetDisplayContextTest
	extends BaseFacetDisplayContextTestCase {

	@ClassRule
	@Rule
	public static final LiferayUnitTestRule liferayUnitTestRule =
		LiferayUnitTestRule.INSTANCE;

	@BeforeClass
	public static void setUpClassUserPermissionUtil() {
		_userPermissionUtilMockedStatic = Mockito.mockStatic(
			UserPermissionUtil.class);
	}

	@AfterClass
	public static void tearDownClassUserPermissionUtil() {
		_userPermissionUtilMockedStatic.close();
	}

	@Override
	public FacetDisplayContext createFacetDisplayContext(String parameterValue)
		throws Exception {

		return createFacetDisplayContext(parameterValue, "count:desc");
	}

	@Override
	public FacetDisplayContext createFacetDisplayContext(
			String parameterValue, String order)
		throws Exception {

		configurationProviderUtilMockedStatic.when(
			() -> ConfigurationProviderUtil.getPortletInstanceConfiguration(
				Mockito.any(), Mockito.any())
		).thenReturn(
			Mockito.mock(UserFacetPortletInstanceConfiguration.class)
		);

		UserSearchFacetDisplayContextBuilder
			userSearchFacetDisplayContextBuilder =
				new UserSearchFacetDisplayContextBuilder(getRenderRequest());

		userSearchFacetDisplayContextBuilder.setFacet(facet);
		userSearchFacetDisplayContextBuilder.setFrequenciesVisible(true);
		userSearchFacetDisplayContextBuilder.setFrequencyThreshold(
			frequencyThreshold);
		userSearchFacetDisplayContextBuilder.setLocale(LocaleUtil.getDefault());
		userSearchFacetDisplayContextBuilder.setMaxTerms(maxTerms);
		userSearchFacetDisplayContextBuilder.setOrder(order);
		userSearchFacetDisplayContextBuilder.setParamValue(parameterValue);
		userSearchFacetDisplayContextBuilder.setUserLocalService(
			_userLocalService);

		return userSearchFacetDisplayContextBuilder.build();
	}

	@Before
	@Override
	public void setUp() throws Exception {
		super.setUp();

		_setUpUserPermissionUtil(true);
	}

	@Override
	@Test
	public void testEmptySearchResultsWithPreviousSelection() throws Exception {
		super.testEmptySearchResultsWithPreviousSelection();

		// Another company

		User user = _userLocalService.fetchUser(_userId);

		Mockito.doReturn(
			RandomTestUtil.randomLong()
		).when(
			user
		).getCompanyId();

		String filterValue = String.valueOf(_userId);

		_assertNoBucketDisplayContexts(filterValue);

		Mockito.doReturn(
			0L
		).when(
			user
		).getCompanyId();

		_assertBucketText(user.getFullName(), filterValue);

		// Unknown user

		_assertNoBucketDisplayContexts(
			String.valueOf(RandomTestUtil.randomLong()));

		// Without view permission

		_setUpUserPermissionUtil(false);

		_assertNoBucketDisplayContexts(filterValue);
	}

	@Override
	@Test
	public void testOneTermWithPreviousSelection() throws Exception {
		super.testOneTermWithPreviousSelection();

		// Another user without view permission

		long userId = RandomTestUtil.randomLong();

		_addUser(userId, RandomTestUtil.randomString());

		setUpTermCollectors(
			facetCollector,
			Arrays.asList(
				createTermCollector(
					String.valueOf(_userId), RandomTestUtil.randomInt()),
				createTermCollector(
					String.valueOf(userId), RandomTestUtil.randomInt())));

		String filterValue = String.valueOf(_userId);

		FacetDisplayContext facetDisplayContext = createFacetDisplayContext(
			filterValue);

		List<BucketDisplayContext> bucketDisplayContexts =
			facetDisplayContext.getBucketDisplayContexts();

		Assert.assertEquals(
			bucketDisplayContexts.toString(), 2, bucketDisplayContexts.size());

		_userPermissionUtilMockedStatic.when(
			() -> UserPermissionUtil.contains(
				Mockito.any(), Mockito.eq(userId), Mockito.anyString())
		).thenReturn(
			false
		);

		User user = _userLocalService.fetchUser(_userId);

		_assertBucketText(user.getFullName(), filterValue);

		// Without view permission

		_setUpUserPermissionUtil(false);

		_assertNoBucketDisplayContexts(String.valueOf(_userId));
	}

	@Override
	protected FacetDisplayContext getFacetDisplayContext(Group group)
		throws Exception {

		UserSearchFacetDisplayContextBuilder
			userSearchFacetDisplayContextBuilder =
				new UserSearchFacetDisplayContextBuilder(
					getRenderRequest(group));

		return userSearchFacetDisplayContextBuilder.build();
	}

	@Override
	protected String getFilterValue(String term) {
		return String.valueOf(_userId);
	}

	@Override
	protected void setUpAsset(String term) throws Exception {
		_userId = RandomTestUtil.randomLong();

		_addUser(_userId, term);
	}

	@Override
	protected void setUpPortletDisplayStyleGroupExternalReferenceCode(
		String externalReferenceCode) {

		UserFacetPortletInstanceConfiguration
			userFacetPortletInstanceConfiguration = Mockito.mock(
				UserFacetPortletInstanceConfiguration.class);

		Mockito.when(
			userFacetPortletInstanceConfiguration.
				displayStyleGroupExternalReferenceCode()
		).thenReturn(
			externalReferenceCode
		);

		configurationProviderUtilMockedStatic.when(
			() -> ConfigurationProviderUtil.getPortletInstanceConfiguration(
				Mockito.any(), Mockito.any())
		).thenReturn(
			userFacetPortletInstanceConfiguration
		);
	}

	@Override
	protected void testOrderBy(
			int[] expectedFrequencies, String[] expectedUserNames,
			int[] frequencies, String order, String[] userNames)
		throws Exception {

		setUpTermCollectors(
			facetCollector,
			_addUsersAndCreateTermCollectors(userNames, frequencies));

		FacetDisplayContext facetDisplayContext = createFacetDisplayContext(
			StringPool.BLANK, order);

		assertFacetOrder(
			facetDisplayContext.getBucketDisplayContexts(), expectedUserNames,
			expectedFrequencies);
	}

	private void _addUser(long userId, String userName) throws Exception {
		User user = Mockito.mock(User.class);

		Mockito.doReturn(
			userName
		).when(
			user
		).getFullName();

		Mockito.doReturn(
			user
		).when(
			_userLocalService
		).fetchUser(
			userId
		);
	}

	private List<TermCollector> _addUsersAndCreateTermCollectors(
			String[] userNames, int[] frequencies)
		throws Exception {

		List<TermCollector> termCollectors = new ArrayList<>();

		for (int i = 1; i <= userNames.length; i++) {
			_addUser(i, userNames[i - 1]);

			termCollectors.add(
				createTermCollector(String.valueOf(i), frequencies[i - 1]));
		}

		return termCollectors;
	}

	private void _assertBucketText(
			String expectedBucketText, String filterValue)
		throws Exception {

		FacetDisplayContext facetDisplayContext = createFacetDisplayContext(
			filterValue);

		List<BucketDisplayContext> bucketDisplayContexts =
			facetDisplayContext.getBucketDisplayContexts();

		BucketDisplayContext bucketDisplayContext = bucketDisplayContexts.get(
			0);

		Assert.assertEquals(
			expectedBucketText, bucketDisplayContext.getBucketText());

		Assert.assertEquals(
			bucketDisplayContexts.toString(), 1, bucketDisplayContexts.size());
	}

	private void _assertNoBucketDisplayContexts(String filterValue)
		throws Exception {

		FacetDisplayContext facetDisplayContext = createFacetDisplayContext(
			filterValue);

		List<BucketDisplayContext> bucketDisplayContexts =
			facetDisplayContext.getBucketDisplayContexts();

		Assert.assertEquals(
			bucketDisplayContexts.toString(), 0, bucketDisplayContexts.size());

		Assert.assertTrue(facetDisplayContext.isRenderNothing());
	}

	private void _setUpUserPermissionUtil(boolean permission) {
		_userPermissionUtilMockedStatic.when(
			() -> UserPermissionUtil.contains(
				Mockito.any(), Mockito.anyLong(), Mockito.anyString())
		).thenReturn(
			permission
		);
	}

	private static MockedStatic<UserPermissionUtil>
		_userPermissionUtilMockedStatic;

	private long _userId;
	private final UserLocalService _userLocalService = Mockito.mock(
		UserLocalService.class);

}