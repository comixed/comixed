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

package org.comixedproject.opds.config;

import lombok.extern.log4j.Log4j2;
import org.springframework.boot.http.converter.autoconfigure.ServerHttpMessageConvertersCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.converter.xml.JacksonXmlHttpMessageConverter;
import tools.jackson.dataformat.xml.XmlMapper;

/**
 * <code>OPDS1XmlMapper</code>
 *
 * @author Darryl L. Pierce
 */
@Configuration
@Log4j2
public class OPDS1XmlMapper {

  @Bean
  public XmlMapper opds1XmlMapper() {
    return XmlMapper.builder().build();
  }

  @Bean
  public ServerHttpMessageConvertersCustomizer opds1XmlConverterCustomizer(
      final XmlMapper opds1XmlMapper) {
    return builder -> builder.withXmlConverter(new JacksonXmlHttpMessageConverter(opds1XmlMapper));
  }
}
