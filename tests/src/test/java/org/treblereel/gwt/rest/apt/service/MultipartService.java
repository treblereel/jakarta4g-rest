/*
 * Copyright (C) 2026 treblereel
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *         http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package org.treblereel.gwt.rest.apt.service;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/api/upload")
@Produces(MediaType.APPLICATION_JSON)
public interface MultipartService {

    @POST
    @Consumes("multipart/form-data")
    String upload(@FormParam("name") String name,
            @FormParam("description") String description);

    @POST
    @Path("/{folder}")
    @Consumes("multipart/form-data")
    void uploadToFolder(@PathParam("folder") String folder,
            @FormParam("fileName") String fileName);

    @POST
    @Path("/with-query")
    @Consumes("multipart/form-data")
    String uploadWithQuery(@QueryParam("overwrite") boolean overwrite,
            @FormParam("content") String content);

    @POST
    @Path("/files")
    @Consumes("multipart/form-data")
    String uploadFiles(@FormParam("title") String title,
            @FormParam("picture") elemental2.dom.Blob picture,
            @FormParam("scan") elemental2.dom.File scan,
            @FormParam("raw") byte[] raw);
}
