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
package org.treblereel.gwt.rest.browser;

import java.nio.ByteBuffer;

import elemental2.dom.Blob;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;

/** Methods that download and upload a file. */
@Path("/api/files")
public interface FileService {

    @GET
    @Path("/{name}")
    @Produces("application/octet-stream")
    byte[] bytes(@PathParam("name") String name);

    @GET
    @Path("/{name}")
    @Produces("application/octet-stream")
    ByteBuffer buffer(@PathParam("name") String name);

    @GET
    @Path("/{name}")
    @Produces("application/octet-stream")
    Blob blob(@PathParam("name") String name);

    @GET
    @Path("/{name}/description")
    String text(@PathParam("name") String name);

    @POST
    String upload(byte[] content);

    @POST
    @Path("/form")
    @jakarta.ws.rs.Consumes("multipart/form-data")
    String form(@jakarta.ws.rs.FormParam("title") String title,
            @jakarta.ws.rs.FormParam("raw") byte[] raw);
}
