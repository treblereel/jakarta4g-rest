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

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

@Path("/api/simple")
@Produces(MediaType.APPLICATION_JSON)
public interface SimpleService {

    @GET
    @Path("/{id}")
    String getById(@PathParam("id") String id);

    @POST
    void create(String body);

    @DELETE
    @Path("/{id}")
    void delete(@PathParam("id") long id);

    @GET
    @Path("/search")
    String search(@QueryParam("q") String query, @QueryParam("page") int page);

    @GET
    @Path("/count")
    int getCount();

    @GET
    @Path("/total")
    long getTotal();

    @GET
    @Path("/active")
    boolean isActive(@PathParam("id") String id);

    @POST
    @Path("/increment")
    int increment(int value);

    @POST
    @Path("/toggle")
    boolean toggle(boolean flag);

    @POST
    @Path("/scale")
    double scale(double factor);
}
