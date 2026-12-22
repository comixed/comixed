/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2023, The ComiXed Project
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

package org.comixedproject.service.plugin;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import lombok.extern.log4j.Log4j2;
import org.comixedproject.messaging.PublishingException;
import org.comixedproject.messaging.plugin.PublishLibraryPluginUpdateAction;
import org.comixedproject.model.plugin.LibraryPlugin;
import org.comixedproject.model.plugin.LibraryPluginProperty;
import org.comixedproject.model.user.ComiXedUser;
import org.comixedproject.plugins.PluginRuntime;
import org.comixedproject.plugins.PluginRuntimeException;
import org.comixedproject.plugins.PluginRuntimeLocator;
import org.comixedproject.repositories.plugin.LibraryPluginRepository;
import org.comixedproject.service.comicbooks.OldComicService;
import org.comixedproject.service.lists.ReadingListService;
import org.comixedproject.service.user.ComiXedUserException;
import org.comixedproject.service.user.UserService;
import org.jspecify.annotations.NonNull;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * <code>LibraryPluginService</code> provides methods for working with instances of {@link
 * LibraryPlugin}
 */
@Service
@Log4j2
public class LibraryPluginService {
  /** The log property name. */
  public static final String PROPERTY_NAME_READING_LIST_SERVICE = "readingListService";

  /** The reading list service property name. */
  public static final String PROPERTY_NAME_LOG = "log";

  /** The comic book ervice property name. */
  public static final String PROPERTY_NAME_COMIC_SERVICE = "comicService";

  @Autowired private LibraryPluginRepository libraryPluginRepository;
  @Autowired private UserService userService;
  @Autowired private PluginRuntimeLocator pluginRuntimeLocator;
  @Autowired private PublishLibraryPluginUpdateAction publishLibraryPluginUpateAction;

  // the following are provided to the plugin runtime and are not used by this service
  @Autowired private OldComicService comicService;
  @Autowired private ReadingListService readingListService;

  /**
   * Returns the list of all configured plugins.
   *
   * @param email the user's email
   * @return the plugin list
   * @throws LibraryPluginException if an error occurs
   */
  public List<LibraryPlugin> getAllPlugins(final String email) throws LibraryPluginException {
    log.debug("Loading user: {}", email);
    try {
      final ComiXedUser user = this.userService.findByEmail(email);
      log.debug("Loading {} plugins", user.isAdmin() ? "all" : "non-admin");
      final List<LibraryPlugin> plugins =
          this.libraryPluginRepository.getAll().stream()
              .filter(plugin -> user.isAdmin() || !plugin.getAdminOnly())
              .filter(plugin -> this.pluginRuntimeLocator.isLanguageAvailable(plugin))
              .toList();
      for (int index = 0; index < plugins.size(); index++) {
        final LibraryPlugin plugin = plugins.get(index);
        plugin.setPluginType(this.pluginRuntimeLocator.getPluginType(plugin));
        plugin.setVersion(this.pluginRuntimeLocator.getPluginVersion(plugin));
      }
      return plugins;
    } catch (ComiXedUserException | PluginRuntimeException error) {
      throw new LibraryPluginException("Failed to load all plugins", error);
    }
  }

  /**
   * Creates a new plugin record.
   *
   * @param pluginLanguage the language
   * @param pluginFilename the plugin
   * @return the saved plugin
   * @throws LibraryPluginException if an error occurs
   */
  @Transactional(rollbackFor = LibraryPluginException.class)
  public LibraryPlugin createPlugin(final String pluginLanguage, final String pluginFilename)
      throws LibraryPluginException {
    try {
      log.debug("Loading libraryPlugin language runtime: {}", pluginLanguage);
      final PluginRuntime pluginRuntime =
          this.pluginRuntimeLocator.getPluginRuntime(pluginLanguage);
      log.trace("Getting libraryPlugin name");
      final String name = pluginRuntime.getName(pluginFilename);
      log.trace("Getting libraryPlugin version");
      final String version = pluginRuntime.getVersion(pluginFilename);
      log.trace("Getting libraryPlugin properties");
      final List<LibraryPluginProperty> properties = pluginRuntime.getProperties(pluginFilename);
      log.debug("Creating libraryPlugin: {} v{}", name, version);
      final LibraryPlugin libraryPlugin =
          new LibraryPlugin(name, name, pluginLanguage, pluginFilename);
      properties.forEach(
          property -> {
            property.setPlugin(libraryPlugin);
            libraryPlugin.getProperties().add(property);
          });
      log.debug("Saving libraryPlugin");
      final LibraryPlugin result = this.libraryPluginRepository.save(libraryPlugin);
      this.doPublishUpdates();
      return result;
    } catch (Exception error) {
      throw new LibraryPluginException("Failed to create plugin", error);
    }
  }

  /**
   * Updates an existing plugin.
   *
   * @param id the plugin id
   * @param adminOnly the admin-only flag
   * @param properties the properties
   * @return the updated plugin
   * @throws LibraryPluginException if an error occurs
   */
  @Transactional(rollbackFor = LibraryPluginException.class)
  public LibraryPlugin updatePlugin(
      final long id, final boolean adminOnly, final Map<String, String> properties)
      throws LibraryPluginException {
    final LibraryPlugin libraryPlugin = this.doLoadPlugin(id);
    log.trace("Setting admin-only={}", adminOnly);
    libraryPlugin.setAdminOnly(adminOnly);
    properties
        .entrySet()
        .forEach(
            entry -> {
              final String name = entry.getKey();
              final String value = entry.getValue();
              final Optional<LibraryPluginProperty> property =
                  libraryPlugin.getProperties().stream()
                      .filter(item -> item.getName().equals(name))
                      .findFirst();
              if (property.isPresent()) {
                log.debug("Updating property: {}={}", name, value);
                property.get().setValue(value);
              } else {
                log.trace("Property not found: {}", name);
              }
            });
    log.debug("Updating libraryPlugin: id={}", id);
    final LibraryPlugin result = this.libraryPluginRepository.save(libraryPlugin);
    this.doPublishUpdates();
    return result;
  }

  /**
   * Deletes the specified plugin.
   *
   * @param id the plugin id
   * @throws LibraryPluginException if an error occurs
   */
  @Transactional(rollbackFor = LibraryPluginException.class)
  public void deletePlugin(final long id) throws LibraryPluginException {
    this.libraryPluginRepository.delete(this.doLoadPlugin(id));
    this.doPublishUpdates();
  }

  /**
   * Runs a plugin against a single comic book.
   *
   * @param pluginId the plugin id
   * @param comicId the comic book id
   * @throws LibraryPluginException if an error occurs
   */
  @Transactional(readOnly = true)
  public void runLibraryPlugin(final long pluginId, final Long comicId)
      throws LibraryPluginException {
    try {
      final LibraryPlugin plugin = this.doLoadPlugin(pluginId);
      final var pluginRuntime = doPreparePluginRuntime(plugin);
      log.debug("Running plugin with id={}", comicId);
      pluginRuntime.execute(plugin, comicId);
    } catch (PluginRuntimeException error) {
      throw new LibraryPluginException("Failed to run plugin", error);
    }
  }

  private @NonNull PluginRuntime doPreparePluginRuntime(final LibraryPlugin plugin)
      throws PluginRuntimeException {
    log.trace("Loading plugin runtime: {}", plugin.getLanguage());
    final PluginRuntime pluginRuntime =
        this.pluginRuntimeLocator.getPluginRuntime(plugin.getLanguage());
    pluginRuntime.addProperty(PROPERTY_NAME_LOG, log);
    log.trace("Adding services to runtime");
    pluginRuntime.addProperty(PROPERTY_NAME_COMIC_SERVICE, this.comicService);
    pluginRuntime.addProperty(PROPERTY_NAME_READING_LIST_SERVICE, this.readingListService);
    return pluginRuntime;
  }

  /**
   * Runs a plugin against a list of comic books.
   *
   * @param pluginId the plugin id
   * @param comicIds the comic book id
   * @throws LibraryPluginException if an error occurs
   */
  @Transactional(rollbackFor = LibraryPluginException.class)
  public void runLibraryPlugin(final long pluginId, final Set<Long> comicIds)
      throws LibraryPluginException {
    try {
      log.trace("Loading plugin: id={}", pluginId);
      final LibraryPlugin plugin = this.doLoadPlugin(pluginId);
      final var pluginRuntime = doPreparePluginRuntime(plugin);
      log.debug("Running plugin with {} id(s)", comicIds.size());
      pluginRuntime.execute(plugin, comicIds);
    } catch (PluginRuntimeException error) {
      throw new LibraryPluginException("Failed to run plugin", error);
    }
  }

  private LibraryPlugin doLoadPlugin(final long id) throws LibraryPluginException {
    log.trace("Loading plugin: id={}", id);
    final LibraryPlugin result = this.libraryPluginRepository.getById(id);
    if (result == null) throw new LibraryPluginException("No such plugin: id=" + id);
    return result;
  }

  private void doPublishUpdates() {
    try {
      this.publishLibraryPluginUpateAction.publish(this.libraryPluginRepository.getAll());
    } catch (PublishingException error) {
      log.error("Failed to publish plugin updates", error);
    }
  }
}
