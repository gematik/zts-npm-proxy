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

package de.gematik.zts.npmproxy;

import static de.gematik.zts.npmproxy.NpmProxyConstants.*;

import de.gematik.zts.npmproxy.exceptions.ServiceUnavailableException;
import de.gematik.zts.npmproxy.model.FhirPackageInfo;
import de.gematik.zts.npmproxy.model.FhirPackageVersionInfo;
import de.gematik.zts.npmproxy.repository.LuceneBackedPackageRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.constraints.Pattern;
import java.nio.file.Path;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferFactory;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.core.io.buffer.DefaultDataBufferFactory;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.reactive.resource.NoResourceFoundException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

/** Implements the externally accessible REST operations for the FHIR-NPM proxy. */
@RestController
@Validated
@Order(1)
@Tag(name = "Package-API", description = "API for accessing FHIR NPM packages")
public class FhirNpmController {

  private final LuceneBackedPackageRepository packageRepository;
  private final DataBufferFactory dataBufferFactory = new DefaultDataBufferFactory();

  public FhirNpmController(LuceneBackedPackageRepository packageRepository) {
    this.packageRepository = packageRepository;
  }

  /**
   * Lists all package information - Attention: This interface is generally not protected at the
   * package level, meaning anyone can download the relevant metadata. Only the downloading of the
   * packages is regulated.
   *
   * @param exchange exchange informationen
   * @param authentication authentisierungs informationen, which you can use, if desired, for
   *     fine-grained access control
   * @param packageName path variable (in this case the package name)
   * @return response, which will be returned to client
   */
  @GetMapping(
      value = {
        "${proxy.npm-path}/{packageName}",
        "${proxy.npm-path}/{packageName}/extendedContent"
      },
      produces = MediaType.APPLICATION_JSON_VALUE)
  @Operation(
      summary = "List package versions",
      description =
          "Endpoint to retrieve all versions for a package name.\n* The payload is compliant with the NPM package version listing.\n* The `dist-tags` element will provide tags on certain versions, like the label of which version is the `latest`.\n* In calculating `latest` the highest stable semver version is used, not the most recently published version.\n* If an author has indicated that the package should no longer be used, the element `unlisted` will be populated for a version.\n")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "A package object with all available versions",
            content =
                @Content(
                    mediaType = "application/json",
                    schema = @Schema(implementation = FhirPackageInfo.class))),
        @ApiResponse(
            responseCode = "404",
            description = "No packages found for the package name",
            content = @Content)
      })
  public Mono<ResponseEntity<Object>> handleGetPackageInfoRequest(
      ServerWebExchange exchange,
      Authentication authentication,
      @PathVariable
          @Pattern(regexp = REGEXP_PACKAGE_NAME, message = MESSAGE_REGEXP_PACKAGE_NAME)
          @Parameter(description = "Name of the package", example = "bfarm.terminologien.ops")
          String packageName,
      @RequestParam(required = false, defaultValue = "false")
          @Parameter(
              description = "Whether to include or exclude prerelease package versions",
              example = "false")
          Boolean prerelease) {

    // Please note: We do not need to address any specific security issues here. All users
    // (authenticated and unauthenticated) are allowed to at least download the package
    // descriptions.
    // Indirect acceptance of the download terms by generating a token
    // is not yet necessary here and only takes effect when packages are actually getting
    // downloaded.

    // Abort process if an initial update of the package information
    // has not yet been performed
    if (!packageRepository.isInitialUpdateSucceeded()) {
      return Mono.error(
          new ServiceUnavailableException(
              "Der Dienst wurde nicht korrekt initialisiert. Bitte versuchen Sie es später erneut."));
    }

    // Transferring the username from the token to the exchange attributes
    exchange.getAttributes().put(ATTRIBUTE_USER, authentication.getName());

    // Loads package information
    Optional<FhirPackageInfo> fhirPackageInfo;
    if (Boolean.FALSE.equals(prerelease)) {
      fhirPackageInfo = packageRepository.findPackageByNameWithoutPrelease(packageName);
    } else {
      fhirPackageInfo = packageRepository.findPackageByName(packageName);
    }

    boolean isExtendedContent =
        exchange.getRequest().getPath().value().endsWith("/extendedContent");

    if (fhirPackageInfo.isEmpty()) {
      // If the package cannot be found, we return a 404 error

      return Mono.error(
          new NoResourceFoundException(
              exchange.getRequest().getURI(),
              "Das angeforderte Paket konnte nicht gefunden werden: " + packageName));

    } else {
      // Prepare the response and set caching headers
      // In general, we want to cache content to reduce the load on the service. However, we must
      // be careful here not to cache content for too long, since the metadata for the packages can
      // certainly
      // change—for example, when new versions are released.
      if (isExtendedContent) {
        return Mono.just(
            ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(600, TimeUnit.SECONDS).cachePublic())
                .body(fhirPackageInfo.get()));
      } else {
        return Mono.just(
            ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(600, TimeUnit.SECONDS).cachePublic())
                .body(removeExtendedContent(fhirPackageInfo.get())));
      }
    }
  }

  private FhirPackageInfo removeExtendedContent(FhirPackageInfo packageInfoSource) {

    if (packageInfoSource == null) {
      return null;
    }

    FhirPackageInfo packageInfoCopy = new FhirPackageInfo();

    packageInfoCopy.setId(packageInfoSource.getId());
    packageInfoCopy.setName(packageInfoSource.getName());
    packageInfoCopy.setDescription(packageInfoSource.getDescription());

    packageInfoCopy.setDistTags(
        packageInfoSource.getDistTags() != null
            ? new ConcurrentHashMap<>(packageInfoSource.getDistTags())
            : null);

    if (packageInfoSource.getVersions() != null) {
      ConcurrentHashMap<String, FhirPackageVersionInfo> versionsCopy = new ConcurrentHashMap<>();
      packageInfoSource
          .getVersions()
          .forEach((key, version) -> {
            if (version != null) {
              versionsCopy.put(key, removeExtendedContentFromVersion(version));
            }
          });
      packageInfoCopy.setVersions(versionsCopy);
    }

    return packageInfoCopy;
  }

  private FhirPackageVersionInfo removeExtendedContentFromVersion(
      FhirPackageVersionInfo packageVersionInfoSource) {

    FhirPackageVersionInfo packageVersionInfoCopy = new FhirPackageVersionInfo();

    packageVersionInfoCopy.setName(packageVersionInfoSource.getName());
    packageVersionInfoCopy.setVersion(packageVersionInfoSource.getVersion());
    packageVersionInfoCopy.setDescription(packageVersionInfoSource.getDescription());
    packageVersionInfoCopy.setDist(packageVersionInfoSource.getDist());
    packageVersionInfoCopy.setFhirVersion(packageVersionInfoSource.getFhirVersion());
    packageVersionInfoCopy.setUrl(packageVersionInfoSource.getUrl());
    packageVersionInfoCopy.setUnlisted(packageVersionInfoSource.getUnlisted());
    packageVersionInfoCopy.setDeprecated(packageVersionInfoSource.getDeprecated());
    packageVersionInfoCopy.setProtectedPackage(packageVersionInfoSource.getProtectedPackage());
    packageVersionInfoCopy.setDownloadConditions(packageVersionInfoSource.getDownloadConditions());
    packageVersionInfoCopy.setAuthor(packageVersionInfoSource.getAuthor());
    packageVersionInfoCopy.setTitle(packageVersionInfoSource.getTitle());
    packageVersionInfoCopy.setAltTitle(packageVersionInfoSource.getAltTitle());

    packageVersionInfoCopy.setStaticKeywords(packageVersionInfoSource.getStaticKeywords());
    packageVersionInfoCopy.setDynamicKeywords(packageVersionInfoSource.getDynamicKeywords());

    packageVersionInfoCopy.setResourceCounts(null);
    packageVersionInfoCopy.setResources(null);

    return packageVersionInfoCopy;
  }

  /**
   * Downloads a specific package version
   *
   * @param exchange exchange informationen
   * @param authentication authentisierungs informationen, which you can use, if desired, for
   *     fine-grained access control
   * @param packageName path variable (package name)
   * @param packageVersion path variable (paket version)
   * @return response, which will be returned to client
   */
  @GetMapping(value = "${proxy.npm-path}/{packageName}/{packageVersion}")
  @Operation(
      summary = "Download a package version",
      description = "Download a specific package version.")
  @ApiResponses(
      value = {
        @ApiResponse(
            responseCode = "200",
            description = "A package object in binary format",
            content =
                @Content(
                    mediaType = "application/tar+gzip",
                    schema = @Schema(implementation = Object.class))),
        @ApiResponse(
            responseCode = "404",
            description = "No packages found for the package name and version",
            content = @Content)
      })
  @SecurityRequirement(name = "BearerAuthentication")
  public ResponseEntity<Flux<DataBuffer>> handleGetPackageVersionRequest(
      ServerWebExchange exchange,
      Authentication authentication,
      @PathVariable
          @Pattern(regexp = REGEXP_PACKAGE_NAME, message = MESSAGE_REGEXP_PACKAGE_NAME)
          @Parameter(description = "Name of the package", example = "bfarm.terminologien.ops")
          String packageName,
      @PathVariable
          @Pattern(regexp = REGEXP_PACKAGE_VERSION, message = MESSAGE_REGEXP_PACKAGE_VERSION)
          @Parameter(description = "Version of the package", example = "2025.0.0")
          String packageVersion) {

    // Abort process if an initial update of the package information
    // has not yet been performed
    if (!packageRepository.isInitialUpdateSucceeded()) {
      throw new ServiceUnavailableException(
          "Der Dienst wurde nicht korrekt initialisiert. Bitte versuchen Sie es später erneut.");
    }

    // Transferring the username from the token to the exchange attributes
    exchange.getAttributes().put(ATTRIBUTE_USER, authentication.getName());

    // Determines the file path
    Optional<Path> path = packageRepository.getPackagePathIndex(packageName, packageVersion);

    // If the package cannot be found, we return a 404 error
    if (path.isEmpty()) {
      throw new NoResourceFoundException(
          exchange.getRequest().getURI(),
          "Die angeforderte Paketversion konnte nicht gefunden werden: "
              + packageName
              + "#"
              + packageVersion);
    }

    // Loads file
    Flux<DataBuffer> dataBufferFlux = DataBufferUtils.read(path.get(), dataBufferFactory, 4096);

    // Prepares response
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_OCTET_STREAM);
    headers.setContentDisposition(
        ContentDisposition.attachment()
            .filename(packageName + "-" + packageVersion + ".tar.gz")
            .build());

    return new ResponseEntity<>(dataBufferFlux, headers, HttpStatus.OK);
  }
}
