/*
 * Copyright (Change Date see Readme), gematik GmbH
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * ******
 *
 * For additional notes and disclaimer from gematik and in case of changes
 * by gematik, find details in the "Readme" file.
 */

package de.gematik.zts.npmproxy.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonPropertyOrder({
  "resourceType",
  "id",
  "url",
  "version",
  "name",
  "title",
  "status",
  "experimental",
  "date",
  "experimental",
  "publisher",
  "contact",
  "description",
  "copyright",
  "language",
  "identifier",
  "extension",
  "sourceFile"
})
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
public class FhirPackageResource {

  @JsonProperty("resourceType")
  String resourceType;

  @JsonProperty("id")
  String id;

  @JsonProperty("url")
  String url;

  @JsonProperty("version")
  String version;

  @JsonProperty("name")
  String name;

  @JsonProperty("title")
  String title;

  @JsonProperty("status")
  String status;

  @JsonProperty("experimental")
  boolean experimental;

  @JsonProperty("date")
  String date;

  @JsonProperty("publisher")
  String publisher;

  @JsonProperty("contact")
  List<FhirPackageContact> contact;

  @JsonProperty("description")
  String description;

  @JsonProperty("copyright")
  String copyright;

  @JsonProperty("language")
  String language;

  // only needed for CodeSystem
  @JsonProperty("identifier")
  List<FhirPackageIdentifier> identifier;

  // only needed for CodeSystem
  @JsonProperty("extension")
  List<FhirPackageExtension> extension;
}
