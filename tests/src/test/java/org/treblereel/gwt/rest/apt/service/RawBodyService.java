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

import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import org.treblereel.gwt.rest.apt.model.User;

/** Methods whose body is a file's bytes. */
@Path("/api/files")
@Produces(MediaType.APPLICATION_JSON)
public interface RawBodyService {

    @PUT
    @Path("/{name}")
    @Consumes("image/png")
    User put(@PathParam("name") String name, @QueryParam("replace") boolean replace,
            byte[] content);

    @POST
    String upload(byte[] content);
}
