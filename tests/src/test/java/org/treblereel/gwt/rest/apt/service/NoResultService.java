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

import java.util.List;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;

import org.treblereel.gwt.rest.apt.model.User;
import org.treblereel.gwt.rest.client.RestPromise;

/** Calls with no result, written with Void, and a list of models as the body. */
@Path("/api/users")
public interface NoResultService {

    @DELETE
    @Path("/{id}")
    RestPromise<Void> remove(@PathParam("id") long id);

    @POST
    @Path("/ping")
    Void ping();

    @POST
    @Path("/batch")
    String saveAll(List<User> users);
}
