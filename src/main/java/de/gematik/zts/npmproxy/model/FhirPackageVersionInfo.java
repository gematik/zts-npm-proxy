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

import com.fasterxml.jackson.annotation.*;
import io.swagger.v3.oas.annotations.media.Schema;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hl7.fhir.r4.model.CodeSystem;
import org.hl7.fhir.r4.model.ConceptMap;
import org.hl7.fhir.r4.model.ContactDetail;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.MetadataResource;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ValueSet;

@Data
@AllArgsConstructor
@NoArgsConstructor
@JsonPropertyOrder({"name", "version", "description"})
@JsonInclude(JsonInclude.Include.NON_NULL)
@JsonIgnoreProperties(ignoreUnknown = true)
@Schema(
    description = "An object describing a specific version of a package",
    title = "FhirPackageVersionInfo")
public class FhirPackageVersionInfo {

  public static final String PACKAGE_DEPRECATION_MESSAGE =
      "This version is deprecated. Please use a different version.";

  @JsonProperty("name")
  @Schema(description = "Package name", example = "bfarm.terminologien.ops")
  private String name;

  @JsonProperty("version")
  @Schema(description = "Package version", example = "2025.0.0")
  private String version;

  @JsonProperty("description")
  @Schema(
      description = "Package description",
      example =
          "Das Package enthält das Systematische Verzeichnis des Operationen- und Prozedurenschlüssels (OPS) im FHIR-Format...")
  private String description;

  @JsonProperty("dist")
  @Schema(
      description = "Distribution information for the version",
      implementation = FhirPackageVersionDistInfo.class)
  private FhirPackageVersionDistInfo dist;

  @JsonProperty("fhirVersion")
  @Schema(description = "Package FHIR version", example = "R4")
  private String fhirVersion;

  @JsonProperty("url")
  @Schema(
      description = "Url for downloading this package",
      example = "https://terminologien.bfarm.de/packages/bfarm.terminologien.ops/2025.0.0")
  private String url;

  @JsonProperty("unlisted")
  @Schema(description = "Indicates if the version is unlisted", example = "false")
  private String unlisted;

  @JsonProperty(value = "deprecated", access = JsonProperty.Access.WRITE_ONLY)
  private String deprecated;

  @JsonProperty("protected")
  @Schema(description = "Indicates if the version of the package is protected", example = "true")
  private Boolean protectedPackage;

  @JsonProperty("download-conditions")
  @Schema(
      description = "Link to the download conditions for the version, if package is protected",
      example = "https://terminologien.bfarm.de/ops-conditions.html")
  private String downloadConditions;

  @JsonProperty("keywords")
  @Schema(description = "A list of keywords associated with the package version", example = "OPS")
  private List<String> keywords;

  @JsonProperty("author")
  @Schema(
      description = "Information about the author of the package version",
      implementation = FhirPackageAuthor.class,
      example = "{ \"name\": \"BfArM\" }")
  private FhirPackageAuthor author;

  @JsonProperty("title")
  @Schema(
      description = "Title of the package version",
      example = "Operationen- und Prozedurenschlüssel (OPS)")
  private String title;

  @JsonProperty("altTitle")
  @Schema(description = "An alternative title of the package version", example = "OPS")
  private String altTitle;

  @JsonProperty("resourceCounts")
  @Schema(
      description = "Shows the number of each resource type",
      implementation = FhirPackageVersionResourceCountsInfo.class)
  private FhirPackageVersionResourceCountsInfo resourceCounts;

  @JsonProperty("resources")
  @Schema(description = "Shows the resources", implementation = FhirPackageResource.class)
  private List<FhirPackageResource> resources;

  @JsonIgnore private Set<String> staticKeywords;
  @JsonIgnore private Set<String> dynamicKeywords;
  @JsonIgnore private FhirPackageArtifactRegistryAnnotations annotations;
  @JsonIgnore private Instant createdAt;
  @JsonIgnore private Instant updatedAt;
  @JsonIgnore private String linkToZts;
  @JsonIgnore private Boolean publishToHl7;

  public void setDist(FhirPackageVersionDistInfo dist) {
    // set dist and update url accordingly
    this.dist = dist;
    if (dist != null && dist.getTarball() != null) {
      this.url = dist.getTarball();
    } else {
      this.url = null;
    }
  }

  public List<String> getKeywords() {

    var combined = new HashSet<String>();
    if (staticKeywords != null && !staticKeywords.isEmpty()) {
      combined.addAll(staticKeywords);
    }

    if (dynamicKeywords != null && !dynamicKeywords.isEmpty()) {
      combined.addAll(dynamicKeywords);
    }

    return combined.stream().toList();
  }

  public void setAnnotations(FhirPackageArtifactRegistryAnnotations annotations) {
    // set annotations and update fields accordingly
    this.annotations = annotations;
    if (annotations != null) {
      this.protectedPackage =
          annotations.getProtectedDownload() != null && annotations.getProtectedDownload();
      this.dynamicKeywords =
          annotations.getAdditionalKeywords() != null
              ? annotations.getAdditionalKeywords().stream()
                  .map(String::toLowerCase)
                  .collect(Collectors.toSet())
              : new HashSet<>();
      this.downloadConditions =
          annotations.getLinkToConditions() != null
              ? annotations.getLinkToConditions().toString()
              : null;

      this.linkToZts =
          annotations.getLinkToZts() != null ? annotations.getLinkToZts().toString() : null;

      if (annotations.getStatus() == FhirPackageArtifactRegistryAnnotations.Status.DEPRECATED) {
        this.unlisted = PACKAGE_DEPRECATION_MESSAGE;
        this.deprecated = PACKAGE_DEPRECATION_MESSAGE;
      } else {
        this.unlisted = null;
        this.deprecated = null;
      }

      this.createdAt = annotations.getCreatedAt();
      this.updatedAt = annotations.getUpdatedAt();

      this.publishToHl7 = annotations.getPublishToHl7() != null && annotations.getPublishToHl7();
    }
  }

  public void setResourceCounts(List<Resource> resources) {
    if (resources != null) {
      int codeSystemCount = 0;
      int conceptMapCount = 0;
      int valueSetCount = 0;

      for (Resource resource : resources) {
        if (resource instanceof CodeSystem) {
          codeSystemCount++;
        } else if (resource instanceof ConceptMap) {
          conceptMapCount++;
        } else if (resource instanceof ValueSet) {
          valueSetCount++;
        }
      }
      this.resourceCounts =
          new FhirPackageVersionResourceCountsInfo(codeSystemCount, conceptMapCount, valueSetCount);
    }
  }

  public void setResources(List<Resource> resources) {

    List<FhirPackageResource> packageResourceList = new ArrayList<>();

    if (resources != null) {
      for (Resource resource : resources) {
        if (!(resource instanceof MetadataResource metadataResource)) {
          throw new IllegalArgumentException(
              String.format(
                  "Resource is not a MetadataResource, cannot create Resource fields: %s",
                  resource.getResourceType()));
        }

        FhirPackageResource packageResource = new FhirPackageResource();
        packageResource.setResourceType(metadataResource.getResourceType().name());
        packageResource.setId(metadataResource.getId());
        packageResource.setUrl(metadataResource.getUrl());
        packageResource.setVersion(metadataResource.getVersion());
        packageResource.setName(metadataResource.getName());
        packageResource.setTitle(metadataResource.getTitle());
        packageResource.setStatus(
            metadataResource.hasStatus() ? metadataResource.getStatus().toCode() : null);
        packageResource.setExperimental(metadataResource.getExperimental());
        packageResource.setDate(
            metadataResource.hasDate() ? metadataResource.getDateElement().asStringValue() : null);
        packageResource.setPublisher(metadataResource.getPublisher());
        packageResource.setDescription(metadataResource.getDescription());
        packageResource.setLanguage(metadataResource.getLanguage());

        addContact(packageResource, metadataResource);
        addResourceTypeSpecificInfos(packageResource, metadataResource);

        packageResourceList.add(packageResource);
      }
      this.resources = packageResourceList;
    }
  }

  private void addContact(FhirPackageResource packageResource, MetadataResource metadataResource) {
    if (metadataResource.hasContact()) {
      List<FhirPackageContact> packageContactList = new ArrayList<>();
      List<FhirPackageTelecom> packageTelecomList = new ArrayList<>();
      for (ContactDetail contact : metadataResource.getContact()) {
        FhirPackageContact packageContact = new FhirPackageContact();

        for (ContactPoint telecom : contact.getTelecom()) {
          FhirPackageTelecom packageTelecom = new FhirPackageTelecom();
          packageTelecom.setSystem(
              telecom.getSystem() != null ? telecom.getSystem().toCode() : null);
          packageTelecom.setValue(telecom.getValue());
          packageTelecomList.add(packageTelecom);
        }
        packageContact.setTelecom(packageTelecomList);
        packageContactList.add(packageContact);
      }
      packageResource.setContact(packageContactList);
    }
  }

  private void addResourceTypeSpecificInfos(
      FhirPackageResource packageResource, MetadataResource metadataResource) {
    switch (metadataResource.getResourceType()) {
      case CodeSystem:
        CodeSystem codeSystem = (CodeSystem) metadataResource;
        packageResource.setCopyright(codeSystem.getCopyright());
        addIdentifier(packageResource, codeSystem);
        addExtension(packageResource, codeSystem);
        break;
      case ValueSet:
        ValueSet valueSet = (ValueSet) metadataResource;
        packageResource.setCopyright(valueSet.getCopyright());
        break;
      case ConceptMap:
        ConceptMap conceptMap = (ConceptMap) metadataResource;
        packageResource.setCopyright(conceptMap.getCopyright());
        break;
      default:
        break;
    }
  }

  private static void addIdentifier(FhirPackageResource packageResource, CodeSystem codeSystem) {
    if (codeSystem.hasIdentifier()) {
      List<FhirPackageIdentifier> packageIdentifierList = new ArrayList<>();
      for (Identifier identifier : codeSystem.getIdentifier()) {
        FhirPackageIdentifier packageIdentifier = new FhirPackageIdentifier();
        packageIdentifier.setSystem(identifier.getSystem());
        packageIdentifier.setUse(identifier.getUse() != null ? identifier.getUse().toCode() : null);
        packageIdentifier.setValue(identifier.getValue());

        packageIdentifierList.add(packageIdentifier);
      }
      packageResource.setIdentifier(packageIdentifierList);
    }
  }

  private void addExtension(FhirPackageResource packageResource, CodeSystem codeSystem) {
    if (codeSystem.hasExtension()) {
      List<FhirPackageExtension> packageExtensionList = new ArrayList<>();

      for (Extension extension : codeSystem.getExtension()) {
        if (extension.getValue() instanceof Period period) {
          FhirPackageExtension packageExtension = new FhirPackageExtension();
          packageExtension.setUrl(extension.getUrl());

          period = (Period) extension.getValue();
          FhirPackageValuePeriod packageValuePeriod = new FhirPackageValuePeriod();
          SimpleDateFormat formatter = new SimpleDateFormat("yyyy-MM-dd");

          if (period.getStart() != null) {
            String start = formatter.format(period.getStart());
            packageValuePeriod.setStart(start);
          }
          if (period.getEnd() != null) {
            String end = formatter.format(period.getEnd());
            packageValuePeriod.setEnd(end);
          }

          packageExtension.setValuePeriod(packageValuePeriod);
          packageExtensionList.add(packageExtension);
        }
        packageResource.setExtension(packageExtensionList);
      }
    }
  }
}
