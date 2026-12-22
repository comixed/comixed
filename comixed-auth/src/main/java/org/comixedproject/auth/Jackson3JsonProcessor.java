/*
 * ComiXed - A digital comic book library management application.
 * Copyright (C) 2026, The ComiXed Project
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

package org.comixedproject.auth;

import io.jsonwebtoken.io.DeserializationException;
import io.jsonwebtoken.io.Deserializer;
import io.jsonwebtoken.io.SerializationException;
import io.jsonwebtoken.io.Serializer;
import java.io.OutputStream;
import java.io.Reader;
import java.util.Map;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * <code>Jackson3JsonProcessor</code> provides JSON serialization and deserialization for JJWT using
 * Jackson 3.
 *
 * @author Darryl L. Pierce
 */
class Jackson3JsonProcessor implements Serializer<Map<String, ?>>, Deserializer<Map<String, ?>> {

  private static final TypeReference<Map<String, ?>> MAP_TYPE = new TypeReference<>() {};

  private final ObjectMapper objectMapper;

  Jackson3JsonProcessor(final ObjectMapper objectMapper) {
    this.objectMapper = objectMapper;
  }

  @Override
  public byte[] serialize(final Map<String, ?> value) throws SerializationException {
    try {
      return this.objectMapper.writeValueAsBytes(value);
    } catch (RuntimeException error) {
      throw new SerializationException("Unable to serialize JWT JSON", error);
    }
  }

  @Override
  public void serialize(final Map<String, ?> value, final OutputStream outputStream)
      throws SerializationException {
    try {
      this.objectMapper.writeValue(outputStream, value);
    } catch (RuntimeException error) {
      throw new SerializationException("Unable to serialize JWT JSON", error);
    }
  }

  @Override
  public Map<String, ?> deserialize(final byte[] bytes) throws DeserializationException {
    try {
      return this.objectMapper.readValue(bytes, MAP_TYPE);
    } catch (RuntimeException error) {
      throw new DeserializationException("Unable to deserialize JWT JSON", error);
    }
  }

  @Override
  public Map<String, ?> deserialize(final Reader reader) throws DeserializationException {
    try {
      return this.objectMapper.readValue(reader, MAP_TYPE);
    } catch (RuntimeException error) {
      throw new DeserializationException("Unable to deserialize JWT JSON", error);
    }
  }
}
