/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2019, The ComiXed Project.
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program. If not, see <http://www.gnu.org/licenses>
 */

package org.comixedproject.service.user;

import static org.comixedproject.service.user.UserService.IMPORT_ROOT_DIRECTORY;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import org.apache.commons.io.FilenameUtils;
import org.comixedproject.adaptors.GenericUtilitiesAdaptor;
import org.comixedproject.messaging.PublishingException;
import org.comixedproject.messaging.user.PublishCurrentUserAction;
import org.comixedproject.model.user.ComiXedRole;
import org.comixedproject.model.user.ComiXedUser;
import org.comixedproject.repositories.users.ComiXedRoleRepository;
import org.comixedproject.repositories.users.ComiXedUserRepository;
import org.comixedproject.service.comicbooks.ComicService;
import org.hibernate.exception.ConstraintViolationException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserServiceTest {
  private static final long TEST_USER_ID = 73L;
  private static final String TEST_EMAIL = "user@somedomain.com";
  private static final String TEST_PASSWORD = "Th1s!15!my!p456w0rd!";
  private static final String TEST_PASSWORD_HASH = "the password hashed";
  private static final String TEST_PROPERTY_NAME = "some.property.name";
  private static final String TEST_PROPERTY_VALUE = "The value of that property";
  private static final String TEST_DENORMALIZED_ROOT_DIRECTORY =
      "/User/comixedreader/Documents/../Downloads/../Library/../Documents/comics";
  private static final boolean TEST_ADMIN = ThreadLocalRandom.current().nextBoolean();
  private static final long TEST_UNREAD_COMIC_IDS = 750;
  private static final long TEST_TOTAL_COMICS = 800L;
  private static final long TEST_READ_COMIC_IDS = TEST_TOTAL_COMICS - TEST_UNREAD_COMIC_IDS;

  @InjectMocks private UserService service;
  @Mock private ComiXedUserRepository userRepository;
  @Mock private ComiXedRoleRepository roleRepository;
  @Mock private ComicService comicService;
  @Mock private GenericUtilitiesAdaptor genericUtilitiesAdaptor;
  @Mock private PublishCurrentUserAction publishCurrentUserAction;
  @Mock private ComiXedUser user;
  @Mock private ComiXedUser savedUser;
  @Mock private ComiXedUser existingUser;
  @Mock private ComiXedUser userRecord;
  @Mock private ComiXedRole adminRole;
  @Mock private ComiXedRole readerRole;

  @Captor private ArgumentCaptor<ComiXedUser> userArgumentCaptor;

  private List<ComiXedUser> userList = new ArrayList<>();
  private List<ComiXedRole> roleList = new ArrayList<>();
  private Set<Long> readComicIdList = new HashSet<>();
  private Set<Long> comicIdList = new HashSet<>();

  @BeforeEach
  void setUp() {
    when(existingUser.getRoles()).thenReturn(roleList);
    for (long index = 0; index < TEST_READ_COMIC_IDS; index++) readComicIdList.add(index);
    when(existingUser.getReadComics()).thenReturn(readComicIdList);
    when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(existingUser);
    when(roleRepository.findByName(ComiXedRole.ADMIN_ROLE)).thenReturn(adminRole);
    when(roleRepository.findByName(ComiXedRole.READER_ROLE)).thenReturn(readerRole);
    when(userRepository.findAll()).thenReturn(userList);
    when(userRepository.save(userArgumentCaptor.capture())).thenReturn(savedUser);
    when(userRepository.saveAndFlush(userArgumentCaptor.capture())).thenReturn(savedUser);
    for (long index = 0; index < TEST_TOTAL_COMICS; index++) comicIdList.add(index);
    when(comicService.getAllIds()).thenReturn(comicIdList);
  }

  @Test
  void findByEmailDoesNotExist() {
    when(userRepository.findByEmail(anyString())).thenReturn(null);

    assertThrows(ComiXedUserException.class, () -> service.findByEmail(TEST_EMAIL));
  }

  @Test
  void findByEmail() throws ComiXedUserException {
    when(userRepository.findByEmail(TEST_EMAIL)).thenReturn(userRecord);

    final ComiXedUser result = service.findByEmail(TEST_EMAIL);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).findByEmail(TEST_EMAIL);
  }

  @Test
  void setUserProperty_publishingException() throws ComiXedUserException, PublishingException {
    when(userRepository.findByEmail(anyString())).thenReturn(user);
    doNothing().when(user).setProperty(anyString(), anyString());
    when(userRepository.save(any(ComiXedUser.class))).thenReturn(userRecord);
    doThrow(PublishingException.class)
        .when(publishCurrentUserAction)
        .publish(any(ComiXedUser.class));

    final ComiXedUser result =
        service.setUserProperty(TEST_EMAIL, TEST_PROPERTY_NAME, TEST_PROPERTY_VALUE);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).findByEmail(TEST_EMAIL);
    verify(user).setProperty(TEST_PROPERTY_NAME, TEST_PROPERTY_VALUE);
    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(userRecord);
  }

  @Test
  void setUserProperty() throws ComiXedUserException, PublishingException {
    when(userRepository.findByEmail(anyString())).thenReturn(user);
    doNothing().when(user).setProperty(anyString(), anyString());
    when(userRepository.save(any(ComiXedUser.class))).thenReturn(userRecord);

    final ComiXedUser result =
        service.setUserProperty(TEST_EMAIL, TEST_PROPERTY_NAME, TEST_PROPERTY_VALUE);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).findByEmail(TEST_EMAIL);
    verify(user).setProperty(TEST_PROPERTY_NAME, TEST_PROPERTY_VALUE);
    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(userRecord);
  }

  @Test
  void setUserProperty_importRootDirectory() throws ComiXedUserException, PublishingException {
    when(userRepository.findByEmail(anyString())).thenReturn(user);
    doNothing().when(user).setProperty(anyString(), anyString());
    when(userRepository.save(any(ComiXedUser.class))).thenReturn(userRecord);

    final ComiXedUser result =
        service.setUserProperty(
            TEST_EMAIL, IMPORT_ROOT_DIRECTORY, TEST_DENORMALIZED_ROOT_DIRECTORY);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).findByEmail(TEST_EMAIL);
    verify(user)
        .setProperty(
            IMPORT_ROOT_DIRECTORY, FilenameUtils.normalize(TEST_DENORMALIZED_ROOT_DIRECTORY));
    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(userRecord);
  }

  @Test
  void deleteUserProperty_publishingException() throws ComiXedUserException, PublishingException {
    when(userRepository.findByEmail(anyString())).thenReturn(user);
    doNothing().when(user).deleteProperty(anyString());
    when(userRepository.save(any(ComiXedUser.class))).thenReturn(userRecord);
    doThrow(PublishingException.class)
        .when(publishCurrentUserAction)
        .publish(any(ComiXedUser.class));

    final ComiXedUser result = service.deleteUserProperty(TEST_EMAIL, TEST_PROPERTY_NAME);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).findByEmail(TEST_EMAIL);
    verify(user).deleteProperty(TEST_PROPERTY_NAME);
    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(userRecord);
  }

  @Test
  void deleteUserProperty() throws ComiXedUserException, PublishingException {
    when(userRepository.findByEmail(anyString())).thenReturn(user);
    doNothing().when(user).deleteProperty(anyString());
    when(userRepository.save(any(ComiXedUser.class))).thenReturn(userRecord);

    final ComiXedUser result = service.deleteUserProperty(TEST_EMAIL, TEST_PROPERTY_NAME);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).findByEmail(TEST_EMAIL);
    verify(user).deleteProperty(TEST_PROPERTY_NAME);
    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(userRecord);
  }

  @Test
  void updateLastLoggedInDate() {
    when(userRepository.save(any(ComiXedUser.class))).thenReturn(userRecord);

    final ComiXedUser result = service.updateLastLoggedInDate(user);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(user).setLastLoginDate(any(Date.class));
    verify(userRepository).save(user);
  }

  @Test
  void updateCurrentUser_invalidId() {
    when(userRepository.getById(anyLong())).thenReturn(null);

    assertThrows(
        ComiXedUserException.class,
        () -> service.updateCurrentUser(TEST_USER_ID, TEST_EMAIL, TEST_PASSWORD));
  }

  @Test
  void updateCurrentUser_saveThrowsException() {
    when(userRepository.getById(anyLong())).thenReturn(user);
    when(genericUtilitiesAdaptor.createHash(any(byte[].class))).thenReturn(TEST_PASSWORD_HASH);
    when(userRepository.save(user)).thenThrow(ConstraintViolationException.class);

    assertThrows(
        ComiXedUserException.class,
        () -> service.updateCurrentUser(TEST_USER_ID, TEST_EMAIL, TEST_PASSWORD));
  }

  @Test
  void updateCurrentUser_publishingException() throws ComiXedUserException, PublishingException {
    when(userRepository.getById(anyLong())).thenReturn(user);
    when(genericUtilitiesAdaptor.createHash(any(byte[].class))).thenReturn(TEST_PASSWORD_HASH);
    when(userRepository.save(user)).thenReturn(userRecord);
    doThrow(PublishingException.class)
        .when(publishCurrentUserAction)
        .publish(any(ComiXedUser.class));

    final ComiXedUser result = service.updateCurrentUser(TEST_USER_ID, TEST_EMAIL, TEST_PASSWORD);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).getById(TEST_USER_ID);
    verify(user).setEmail(TEST_EMAIL);
    verify(user).setPasswordHash(TEST_PASSWORD_HASH);
    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(userRecord);
  }

  @Test
  void updateCurrentUser() throws ComiXedUserException, PublishingException {
    when(userRepository.getById(anyLong())).thenReturn(user);
    when(genericUtilitiesAdaptor.createHash(any(byte[].class))).thenReturn(TEST_PASSWORD_HASH);
    when(userRepository.save(user)).thenReturn(userRecord);

    final ComiXedUser result = service.updateCurrentUser(TEST_USER_ID, TEST_EMAIL, TEST_PASSWORD);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).getById(TEST_USER_ID);
    verify(user).setEmail(TEST_EMAIL);
    verify(user).setPasswordHash(TEST_PASSWORD_HASH);
    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(userRecord);
  }

  @Test
  void updateCurrentUser_nullPassword() throws ComiXedUserException {
    when(userRepository.getById(anyLong())).thenReturn(user);
    when(userRepository.save(user)).thenReturn(userRecord);

    final ComiXedUser result = service.updateCurrentUser(TEST_USER_ID, TEST_EMAIL, null);

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).getById(TEST_USER_ID);
    verify(user).setEmail(TEST_EMAIL);
    verify(user, never()).setPasswordHash(anyString());
    verify(userRepository).save(user);
  }

  @Test
  void updateCurrentUser_emptyPassword() throws ComiXedUserException {
    when(userRepository.getById(anyLong())).thenReturn(user);
    when(userRepository.save(user)).thenReturn(userRecord);

    final ComiXedUser result = service.updateCurrentUser(TEST_USER_ID, TEST_EMAIL, " ");

    assertNotNull(result);
    assertSame(userRecord, result);

    verify(userRepository).getById(TEST_USER_ID);
    verify(user).setEmail(TEST_EMAIL);
    verify(user, never()).setPasswordHash(anyString());
    verify(userRepository).save(user);
  }

  @Test
  void hasAdminAccounts_noUsers() {
    userList.clear();

    final boolean result = service.hasAdminAccounts();

    assertFalse(result);

    verify(userRepository).findAll();
  }

  @Test
  void hasAdminAccounts_noAdminUsers() {
    when(user.isAdmin()).thenReturn(false);
    userList.add(user);

    final boolean result = service.hasAdminAccounts();

    assertFalse(result);

    verify(userRepository).findAll();
  }

  @Test
  void hasAdminAccounts() {
    when(user.isAdmin()).thenReturn(true);
    userList.add(user);

    final boolean result = service.hasAdminAccounts();

    assertTrue(result);

    verify(userRepository).findAll();
  }

  @Test
  void createAdminAccount_hasExistingAdmin() {
    when(user.isAdmin()).thenReturn(true);
    userList.add(user);

    assertThrows(
        ComiXedUserException.class, () -> service.createAdminAccount(TEST_EMAIL, TEST_PASSWORD));
  }

  @Test
  void CreateAdminAccount_emailAlreadyUsed() {
    when(user.isAdmin()).thenReturn(false);
    userList.add(user);
    when(userRepository.findByEmail(anyString())).thenReturn(user);

    assertThrows(
        ComiXedUserException.class, () -> service.createAdminAccount(TEST_EMAIL, TEST_PASSWORD));
  }

  @Test
  void createAdminAccount() throws ComiXedUserException {
    userList.clear();

    when(userRepository.findByEmail(anyString())).thenReturn(null);
    when(userRepository.save(userArgumentCaptor.capture())).thenReturn(userRecord);
    when(genericUtilitiesAdaptor.createHash(any(byte[].class))).thenReturn(TEST_PASSWORD_HASH);

    service.createAdminAccount(TEST_EMAIL, TEST_PASSWORD);

    final ComiXedUser createdUser = userArgumentCaptor.getValue();
    assertEquals(TEST_EMAIL, createdUser.getEmail());
    assertEquals(TEST_PASSWORD_HASH, createdUser.getPasswordHash());
    assertTrue(createdUser.getRoles().contains(adminRole));
    assertTrue(createdUser.getRoles().contains(readerRole));
    assertNotNull(createdUser.getLastLoginDate());

    verify(userRepository).findAll();
    verify(userRepository).findByEmail(TEST_EMAIL);
    verify(genericUtilitiesAdaptor).createHash(TEST_PASSWORD.getBytes());
    verify(userRepository).save(createdUser);
  }

  @Test
  void getUserAccountList() {
    final List<ComiXedUser> result = service.getUserAccountList();
    assertNotNull(result);
    assertSame(userList, result);

    verify(userRepository).findAll();
  }

  @Test
  void createUserAccount_emailAlreadyUsed() {
    when(userRepository.findByEmail(anyString())).thenReturn(user);

    assertThrows(
        ComiXedUserException.class,
        () -> service.createUserAccount(TEST_EMAIL, TEST_PASSWORD, TEST_ADMIN));
  }

  @Test
  void createUserAccount_isAdmin() throws ComiXedUserException {
    when(userRepository.findByEmail(anyString())).thenReturn(null);

    final List<ComiXedUser> result = service.createUserAccount(TEST_EMAIL, TEST_PASSWORD, true);

    assertNotNull(result);
    assertSame(userList, result);

    final ComiXedUser createdUser = userArgumentCaptor.getValue();
    assertEquals(TEST_EMAIL, createdUser.getEmail());
    assertTrue(createdUser.getRoles().contains(adminRole));
    assertTrue(createdUser.getRoles().contains(readerRole));

    verify(userRepository).findByEmail(TEST_EMAIL);
    verify(userRepository).saveAndFlush(createdUser);
  }

  @Test
  void createUserAccount_isNotAdmin() throws ComiXedUserException {
    when(userRepository.findByEmail(anyString())).thenReturn(null);

    final List<ComiXedUser> result = service.createUserAccount(TEST_EMAIL, TEST_PASSWORD, false);

    assertNotNull(result);
    assertSame(userList, result);

    final ComiXedUser createdUser = userArgumentCaptor.getValue();
    assertEquals(TEST_EMAIL, createdUser.getEmail());
    assertFalse(createdUser.getRoles().contains(adminRole));
    assertTrue(createdUser.getRoles().contains(readerRole));

    verify(userRepository).findByEmail(TEST_EMAIL);
    verify(userRepository).saveAndFlush(createdUser);
  }

  @Test
  void updateUserAccount_invalidUser() {
    when(userRepository.getById(anyLong())).thenReturn(null);

    assertThrows(
        ComiXedUserException.class,
        () -> service.updateUserAccount(TEST_USER_ID, TEST_EMAIL, TEST_PASSWORD, TEST_ADMIN));
  }

  @Test
  void updateUserAccount_removeAdminFromLastAdmin() {
    when(existingUser.isAdmin()).thenReturn(true);
    when(userRepository.getById(anyLong())).thenReturn(existingUser);
    when(savedUser.isAdmin()).thenReturn(true);

    userList.add(savedUser);

    assertThrows(
        ComiXedUserException.class,
        () -> service.updateUserAccount(TEST_USER_ID, TEST_EMAIL, TEST_PASSWORD, false));
  }

  @Test
  void updateUserAccount_removeAdmin() throws ComiXedUserException {
    when(existingUser.isAdmin()).thenReturn(true);
    when(userRepository.getById(anyLong())).thenReturn(existingUser);
    when(savedUser.isAdmin()).thenReturn(true);

    userList.add(savedUser);
    userList.add(savedUser);

    final List<ComiXedUser> result =
        service.updateUserAccount(TEST_USER_ID, TEST_EMAIL.substring(1), TEST_PASSWORD, false);

    assertNotNull(result);
    assertSame(userList, result);

    final ComiXedUser updatedUser = userArgumentCaptor.getValue();
    assertNotNull(updatedUser);

    verify(existingUser).setEmail(TEST_EMAIL.substring(1));
    verify(existingUser).addRole(readerRole);
    verify(existingUser, never()).addRole(adminRole);

    verify(userRepository).getById(TEST_USER_ID);
    verify(userRepository).saveAndFlush(updatedUser);
  }

  @Test
  void updateUserAccount_addAdmin() throws ComiXedUserException {
    when(userRepository.getById(anyLong())).thenReturn(existingUser);

    final List<ComiXedUser> result =
        service.updateUserAccount(TEST_USER_ID, TEST_EMAIL.substring(1), TEST_PASSWORD, true);

    assertNotNull(result);
    assertSame(userList, result);

    final ComiXedUser updatedUser = userArgumentCaptor.getValue();
    assertNotNull(updatedUser);

    verify(existingUser).setEmail(TEST_EMAIL.substring(1));
    verify(existingUser).addRole(readerRole);
    verify(existingUser).addRole(adminRole);

    verify(userRepository).getById(TEST_USER_ID);
    verify(userRepository).saveAndFlush(updatedUser);
  }

  @Test
  void deleteUserAccount_invalidUser() {
    when(userRepository.getById(anyLong())).thenReturn(null);

    assertThrows(ComiXedUserException.class, () -> service.deleteUserAccount(TEST_USER_ID));
  }

  @Test
  void deleteUserAccount_lastAdminAccount() {
    when(existingUser.isAdmin()).thenReturn(true);
    when(userRepository.getById(anyLong())).thenReturn(existingUser);
    when(savedUser.isAdmin()).thenReturn(true);
    userList.add(savedUser);

    assertThrows(ComiXedUserException.class, () -> service.deleteUserAccount(TEST_USER_ID));
  }

  @Test
  void deleteUserAccount() throws ComiXedUserException {
    when(existingUser.isAdmin()).thenReturn(true);
    when(userRepository.getById(anyLong())).thenReturn(existingUser);
    when(savedUser.isAdmin()).thenReturn(true);
    userList.add(savedUser);
    userList.add(savedUser);

    service.deleteUserAccount(TEST_USER_ID);

    verify(userRepository).getById(TEST_USER_ID);
    verify(userRepository).delete(existingUser);
  }

  @Test
  void saveUser_publishException() throws PublishingException {
    doThrow(PublishingException.class)
        .when(publishCurrentUserAction)
        .publish(any(ComiXedUser.class));

    service.save(user);

    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(savedUser);
  }

  @Test
  void saveUser() throws PublishingException {
    service.save(user);

    verify(userRepository).save(user);
    verify(publishCurrentUserAction).publish(savedUser);
  }

  @Test
  void getComicIdsForUser_invalidUser() {
    when(userRepository.findByEmail(anyString())).thenReturn(null);

    assertThrows(ComiXedUserException.class, () -> service.getComicIdsForUser(TEST_EMAIL, true));
  }

  @Test
  void getComicIdsForUser_unread() throws ComiXedUserException {
    final Collection<Long> result = service.getComicIdsForUser(TEST_EMAIL, true);

    assertEquals(TEST_UNREAD_COMIC_IDS, result.size());
  }

  @Test
  void getComicIdsForUser_read() throws ComiXedUserException {
    final Collection<Long> result = service.getComicIdsForUser(TEST_EMAIL, false);

    assertEquals(TEST_READ_COMIC_IDS, result.size());
  }
}
