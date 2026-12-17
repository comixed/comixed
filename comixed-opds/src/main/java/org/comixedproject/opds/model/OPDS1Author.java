/*
 * Copyright (C) 2026 Darryl L. Pierce
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package org.comixedproject.opds.model;

import lombok.NonNull;
import lombok.extern.log4j.Log4j2;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;

@Log4j2
public record OPDS1Author(
    @NonNull @JacksonXmlProperty(localName = "name", namespace = OPDS1Feed.ATOM_NAMESPACE)
        String name) {}
