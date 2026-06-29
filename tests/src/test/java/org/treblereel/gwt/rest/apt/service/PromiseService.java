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

import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.core.MediaType;

import org.treblereel.gwt.rest.apt.model.User;
import org.treblereel.gwt.rest.client.RestPromise;

@Path("/api")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
public interface PromiseService {

    @GET
    @Path("/simple/{id}")
    RestPromise<String> getById(@PathParam("id") String id);

    @GET
    @Path("/users/{id}")
    RestPromise<User> getUser(@PathParam("id") long id);

    @POST
    @Path("/users")
    RestPromise<User> createUser(User user);

    @GET
    @Path("/simple/notfound")
    RestPromise<String> getNotFound();
}
