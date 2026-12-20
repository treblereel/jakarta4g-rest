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

import java.nio.ByteBuffer;

import elemental2.dom.Blob;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.treblereel.gwt.rest.client.RestPromise;

/** Methods that download a file. */
@Path("/api/download")
@Produces("application/octet-stream")
public interface DownloadService {

    @GET
    @Path("/{name}")
    byte[] bytes(@PathParam("name") String name);

    @GET
    @Path("/{name}")
    ByteBuffer buffer(@PathParam("name") String name);

    @GET
    @Path("/{name}")
    Blob blob(@PathParam("name") String name);

    /** The method of issue #1. */
    @GET
    @Path("/raw")
    @Produces(MediaType.WILDCARD)
    byte[] raw(@QueryParam("path") String path);

    @GET
    @Path("/{name}")
    RestPromise<byte[]> later(@PathParam("name") String name);
}

