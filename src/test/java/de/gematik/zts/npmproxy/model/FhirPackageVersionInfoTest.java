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

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.GregorianCalendar;
import java.util.List;
import org.hl7.fhir.r4.model.CodeSystem;
import org.hl7.fhir.r4.model.ConceptMap;
import org.hl7.fhir.r4.model.ContactDetail;
import org.hl7.fhir.r4.model.ContactPoint;
import org.hl7.fhir.r4.model.ContactPoint.ContactPointSystem;
import org.hl7.fhir.r4.model.Extension;
import org.hl7.fhir.r4.model.Identifier;
import org.hl7.fhir.r4.model.Identifier.IdentifierUse;
import org.hl7.fhir.r4.model.Period;
import org.hl7.fhir.r4.model.Resource;
import org.hl7.fhir.r4.model.ValueSet;
import org.junit.jupiter.api.Test;

class FhirPackageVersionInfoTest {

  @Test
  void testAddContactsFromResources() {
    FhirPackageVersionInfo packageVersionInfo = new FhirPackageVersionInfo();
    List<Resource> resourceList = new ArrayList<>();

    CodeSystem testCodeSystem = new CodeSystem();
    ContactDetail testContactDetail = new ContactDetail();
    ContactPoint testContactPoint = new ContactPoint();
    testContactPoint.setValue("testValue");
    testContactPoint.setSystem(ContactPointSystem.SMS);

    testContactDetail.addTelecom(testContactPoint);
    testCodeSystem.addContact(testContactDetail);
    resourceList.add(testCodeSystem);
    packageVersionInfo.setResources(resourceList);

    assertThat(
            packageVersionInfo
                .getResources()
                .getFirst()
                .getContact()
                .getFirst()
                .getTelecom()
                .getFirst()
                .getValue())
        .isEqualTo("testValue");
  }

  @Test
  void testAddCopyrightAndResourceCountsFromReosurces() {
    FhirPackageVersionInfo packageVersionInfo = new FhirPackageVersionInfo();
    List<Resource> resourceList = new ArrayList<>();

    ValueSet testValueSet = new ValueSet();
    testValueSet.setCopyright("copyrightValueSet");
    ConceptMap testConceptMap = new ConceptMap();
    testConceptMap.setCopyright("copyrightConceptMap");

    resourceList.add(testValueSet);
    resourceList.add(testConceptMap);
    packageVersionInfo.setResources(resourceList);
    packageVersionInfo.setResourceCounts(resourceList);

    assertThat(packageVersionInfo.getResourceCounts().getValueSet()).isEqualTo(1);
    assertThat(packageVersionInfo.getResourceCounts().getConceptMap()).isEqualTo(1);
    assertThat(packageVersionInfo.getResources().getFirst().getCopyright())
        .isEqualTo("copyrightValueSet");
    assertThat(packageVersionInfo.getResources().get(1).getCopyright())
        .isEqualTo("copyrightConceptMap");
  }

  @Test
  void testAddIdentifierFromResources() {
    FhirPackageVersionInfo packageVersionInfo = new FhirPackageVersionInfo();
    List<Resource> resourceList = new ArrayList<>();

    CodeSystem testCodeSytem = new CodeSystem();
    Identifier testIdentifier = new Identifier();
    testIdentifier.setSystem("testSystem");
    testIdentifier.setUse(IdentifierUse.OFFICIAL);
    testIdentifier.setValue("testValue");

    testCodeSytem.addIdentifier(testIdentifier);
    resourceList.add(testCodeSytem);
    packageVersionInfo.setResources(resourceList);

    assertThat(packageVersionInfo.getResources().getFirst().getIdentifier().getFirst().getSystem())
        .isEqualTo("testSystem");
    assertThat(packageVersionInfo.getResources().getFirst().getIdentifier().getFirst().getUse())
        .isEqualTo("official");
    assertThat(packageVersionInfo.getResources().getFirst().getIdentifier().getFirst().getValue())
        .isEqualTo("testValue");
  }

  @Test
  void testAddExtensionFromResources() {
    FhirPackageVersionInfo packageVersionInfo = new FhirPackageVersionInfo();
    List<Resource> resourceList = new ArrayList<>();

    CodeSystem testCodeSytem = new CodeSystem();
    Extension testExtension = new Extension();
    testExtension.setUrl("testUrl");
    Period testPeriod = new Period();
    testPeriod.setStart(new GregorianCalendar(2026, Calendar.DECEMBER, 24).getTime());
    testPeriod.setEnd(new GregorianCalendar(2026, Calendar.DECEMBER, 31).getTime());

    testExtension.setValue(testPeriod);
    testCodeSytem.addExtension(testExtension);
    resourceList.add(testCodeSytem);
    packageVersionInfo.setResources(resourceList);

    assertThat(packageVersionInfo.getResources().getFirst().getExtension().getFirst().getUrl())
        .isEqualTo("testUrl");
    assertThat(
            packageVersionInfo
                .getResources()
                .getFirst()
                .getExtension()
                .getFirst()
                .getValuePeriod()
                .getStart())
        .isEqualTo("2026-12-24");
    assertThat(
            packageVersionInfo
                .getResources()
                .getFirst()
                .getExtension()
                .getFirst()
                .getValuePeriod()
                .getEnd())
        .isEqualTo("2026-12-31");
  }
}
