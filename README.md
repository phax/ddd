# DDD

<!-- ph-badge-start -->
[![Sonatype Central](https://maven-badges.sml.io/sonatype-central/com.helger/ddd-parent-pom/badge.svg)](https://maven-badges.sml.io/sonatype-central/com.helger/ddd-parent-pom/)
[![javadoc](https://javadoc.io/badge2/com.helger/ddd-model/javadoc.svg)](https://javadoc.io/doc/com.helger/ddd-model)

> If this project saved you some time or made your day a little easier, a star would mean a lot — it helps others find it too.
<!-- ph-badge-end -->

Document Details Determinator - determine [VESID](https://github.com/phax/ph-diver)s from payload to use with https://github.com/phax/phive and https://github.com/phax/phive-rules

This project helps to determine the VESID from arbitrary payloads.
Currently only XML payloads are supported.

You can test DDD via a web frontend at https://peppol.helger.com/public/locale-en_US/menuitem-tools-ddd

This project is part of my Peppol solution stack. See https://github.com/phax/peppol for other components and libraries in that area.

# Concept

A set of relevant fields for business documents is defined. Currently these are (see enum `EDDDSourceField`):
* Customization ID
* Process ID
* Business Document ID
* Sender ID (comprised of scheme and value)
* Sender Name
* Sender Country Code - added in v0.1.4
* Receiver ID (comprised of scheme and value)
* Receiver Name
* Receiver Country Code - added in v0.1.4

These fields are to be determined differently depending on a specific syntax (see class `DDDSyntax`).
Each syntax is uniquely determined by the combination of the XML root element namespace URI and local name.

DDD offers a mapping of the above mentioned fields on a set of predefined syntaxes (in alphabetical order):
* Cross Domain Acknowledgement and Response D22B (ID `cdar`) - added in v0.8.8
* Cross Industry Invoice (ID `cii`) - renamed from `cii-d16b` in v0.8.8
* ebInterface 3.0 (ID `ebinterface-3p0`) - added in v0.8.6
* ebInterface 3.0.2 (ID `ebinterface-3p02`) - added in v0.8.6
* ebInterface 4.0 (ID `ebinterface-4p0`) - added in v0.8.6
* ebInterface 4.1 (ID `ebinterface-4p1`) - added in v0.8.6
* ebInterface 4.2 (ID `ebinterface-4p2`) - added in v0.8.6
* ebInterface 4.3 (ID `ebinterface-4p3`) - added in v0.8.6
* ebInterface 5.0 (ID `ebinterface-5p0`) - added in v0.8.6
* ebInterface 6.0 (ID `ebinterface-6p0`) - added in v0.8.6
* ebInterface 6.1 (ID `ebinterface-6p1`) - added in v0.8.6
* fatturaPA 1.2 (ID `fatturapa-12`) - added in v0.3.2
* KSeF FA(1) (ID `ksef-fa1`) - added in v0.8.6
* KSeF FA(2) (ID `ksef-fa2`) - added in v0.8.6
* KSeF FA(3) (ID `ksef-fa3`) - added in v0.8.6
* OSA InvoiceAnnulment 2.0 (ID `osa-invoice-annulment-2`) - added in v0.8.7
* OSA InvoiceAnnulment 3.0 (ID `osa-invoice-annulment-3`) - added in v0.8.7
* OSA InvoiceData 2.0 (ID `osa-invoice-data-2`) - added in v0.8.7
* OSA InvoiceData 3.0 (ID `osa-invoice-data-3`) - added in v0.8.7
* Peppol End User Statistics Report (ID `peppol-eusr`) - added in v0.2.0
* Peppol Tax Data Document (ID `peppol-tdd`) - added in v0.8.1
* Peppol OM Tax Data Document (ID `peppol-om-tdd`) - added in v0.8.6
* Peppol SK Tax Data Document (ID `peppol-sk-tdd`) - added in v0.8.3
* Peppol ViDA Pilot Tax Data Document (ID `peppol-vida-tdd`) - added in v0.8.3
* Peppol Transaction Statistics Report (ID `peppol-tsr`) - added in v0.2.0
* UBL 2.x Application Response (ID `ubl2-applicationresponse`) - added in v0.1.4
* UBL 2.x Catalogue (ID `ubl2-catalogue`) - added in v0.3.0
* UBL 2.x Catalogue Deletion (ID `ubl2-cataloguedeletion`) - added in v0.3.0
* UBL 2.x Catalogue Item Specification Update (ID `ubl2-catalogueitemspecificationupdate`) - added in v0.3.0
* UBL 2.x Catalogue Pricing Update (ID `ubl2-cataloguepricingupdate`) - added in v0.3.0
* UBL 2.x Catalogue Request (ID `ubl2-cataloguerequest`) - added in v0.3.0
* UBL 2.x Credit Note (ID `ubl2-creditnote`)
* UBL 2.x Despatch Advice (ID `ubl2-despatchadvice`) - added in v0.1.1
* UBL 2.x Invoice (ID `ubl2-invoice`)
* UBL 2.x Order (ID `ubl2-order`) - added in v0.1.1
* UBL 2.x Order Cancellation (ID `ubl2-ordercancellation`) - added in v0.3.0
* UBL 2.x Order Change (ID `ubl2-orderchange`) - added in v0.3.0
* UBL 2.x Order Response (ID `ubl2-orderresponse`) - added in v0.1.1
* UBL 2.x Order Response Simple (ID `ubl2-orderresponsesimple`) - added in v0.3.0
* UBL 2.x Receipt Advice (ID `ubl2-receiptadvice`) - added in v0.9.3
* UBL 2.x Reminder (ID `ubl2-reminder`) - added in v0.3.0
* UBL 2.x Statement (ID `ubl2-statement`) - added in v0.3.0
* UBL 2.x Transport Execution Plan (ID `ubl2-transportexecutionplan`) - added in v0.9.3
* UBL 2.x Transport Execution Plan Request (ID `ubl2-transportexecutionplanrequest`) - added in v0.9.3
* UBL 2.x Transportation Status (ID `ubl2-transportationstatus`) - added in v0.9.3
* UBL 2.x Transportation Status Request (ID `ubl2-transportationstatusrequest`) - added in v0.9.3
* UBL 2.x Utility Statement (ID `ubl2-utilitystatement`) - added in v0.3.0
* UBL 2.x Waybill (ID `ubl2-waybill`) - added in v0.9.3
* UBL 2.x Weight Statement (ID `ubl2-weightstatement`) - added in v0.9.3
* ZUGFeRD 1.0 (ID `zugferd1`) - added in v0.4.3

The goal is to deduce certain (missing) values based on other values (class `DDDValueProviderPerSyntax`).
The deducible values are currently (in enum `EDDDDeterminedField`):
* Process ID (especially for CII based syntaxes)
* VESID (for selecting the correct validation rules) - see https://github.com/phax/ph-diver for details
* Syntax Version (especially for UBL, where the same namespace URI and local element name is shared)
* Profile Name (mainly to indicate what was found - should be globally unique; added in v0.1.2)

# How to use it

The entry point is the class `DocumentDetailsDeterminator` which requires an instance of `DDDSyntaxList` and an instance of `DDDValueProviderList`.
DDD ships with a predefined list of syntax mappings. The default syntax mapping is created via `DDDSyntaxList.getDefaultSyntaxList ()`.
DDD also ships with a predefined list of value providers. The default value provider is created via `DDDValueProviderList.getDefaultValueProviderList ()`.
Both syntax mapping and value providers are read-only objects and may only be created once.

So the simplest way to create a new `DocumentDetailsDeterminator` is like this:

```java
final DocumentDetailsDeterminator aDDD = 
   new DocumentDetailsDeterminator (DDDSyntaxList.getDefaultSyntaxList (),
                                    DDDValueProviderList.getDefaultValueProviderList ());
```

This object can be used to determine multiple document details via the following API:

```java
final Element aRootElement = ...;
final DocumentDetails aDD = aDDD.findDocumentDetails (aRootElement);
// aDD may be null
```

The variable `aRootElement` indicates a `org.w3c.dom.Element` node representing the document to be determined.
The resulting details are in the object `aDD` of type `DocumentDetails`.

# Syntaxes

DDD is about determining XML document types, so the determination of the overall syntax is based on the
  root element namespace URI and local element name.
  
So e.g. for the following file snippet
```xml
<Invoice xmlns:cac="urn:oasis:names:specification:ubl:schema:xsd:CommonAggregateComponents-2"
    xmlns:cbc="urn:oasis:names:specification:ubl:schema:xsd:CommonBasicComponents-2"
    xmlns="urn:oasis:names:specification:ubl:schema:xsd:Invoice-2">
  <cbc:CustomizationID>urn:cen.eu:en16931:2017#compliant#urn:fdc:peppol.eu:2017:poacc:billing:3.0</cbc:CustomizationID>
  ...    
</Invoice>
```

The root element namespace URI is `urn:oasis:names:specification:ubl:schema:xsd:Invoice-2` and the local element name is `Invoice`.

Each syntax has the following properties:
* an internal identifier (e.g. `ubl2-invoice` for the UBL 2.1 Invoice)
* a display name for the syntax (e.g. `UBL 2.x Invoice`)  
* a set of XPath expressions to determine the generic document details fields. Not each syntax of course needs to support all the fields. Supported fields are:

| Field                 | ID                    |
| --------------------- | --------------------- |
| Customization ID      | `CustomizationID`     |
| Process ID            | `ProcessID`           |
| Business Document ID  | `BusinessDocumentID`  |
| Sender ID Scheme      | `SenderIDScheme`      |
| Sender ID Value       | `SenderIDValue`       |
| Sender Name           | `SenderName`          |
| Sender Country Code   | `SenderCountryCode`   |
| Receiver ID Scheme    | `ReceiverIDScheme`    |
| Receiver ID Value     | `ReceiverIDValue`     |
| Receiver Name         | `ReceiverName`        |
| Receiver Country Code | `ReceiverCountryCode` |

The XML Schema for syntax list can be found at https://github.com/phax/ddd/tree/main/src/main/resources/schemas

## Adding custom syntaxes

The default syntax list is included inside DDD.
It can be accessed via `DDDSyntaxList.getDefaultSyntaxList ()`.

To add new syntaxes, you need to provide your own rule file, and read it via `DDDSyntaxList.readFromXML`.
Afterwards, the default list and the newly read syntax list can be merged via `DDDSyntaxList.createMergedSyntaxList`.

Please note that when merging syntax lists, each syntax must be unique. There is no overwriting, just adding of syntaxes.

To also replace or remove built-in syntaxes, use the `ddd-custom` module (since v1.0.0) - see [Customisation with ddd-custom](#customisation-with-ddd-custom).

**Security note:** a syntax file is trusted code, not data.
The XPath expressions it contains are evaluated as they are, and when Saxon is on the class path (DDD prefers it, and phive brings it in) they can use XPath functions such as `doc` and `unparsed-text`.
That means a syntax file can read local files or request URLs, and the values read end up in the resulting `DocumentDetails`.
Only load syntax files from sources that you trust as much as your application code, and never accept them from end users.

# Value Providers

The DDD Value Providers determines the specific "profile" or "subsets" of a syntax, based on one or more specific values.

E.g. for the syntax "UBL 2.x Invoice", if the `CustomizationID` has the value `urn:cen.eu:en16931:2017#compliant#urn:xeinkauf.de:kosit:xrechnung_3.0` than
  it is an "XRechnung UBL Invoice 3.0" which uses syntax version (UBL) `2.1` and the VESID for validation is `de.xrechnung:ubl-invoice:3.0.2`.

The XML Schema for value provider list can be found at https://github.com/phax/ddd/tree/main/src/main/resources/schemas

## Flags

Some determined details have so called `flags` as indicator to generic use cases. 
Each details can have 0 to unbounded entries.
They were introduced in DDD v0.5.0.

Example for actually used flags:
* **`IsEN16931-2017CIUS`** - indicates that a document type is a CIUS to EN 16931:2017
* **`IsEN16931-2026CIUS`** - indicates that a document type is a CIUS to EN 16931:2026

## Adding custom value providers

The default syntax list is included inside DDD.
It can be accessed via `DDDValueProviderList.getDefaultValueProviderList ()`.

To add new value providers, you need to provide your own rule file, and read it via `DDDValueProviderList.readFromXML`.
Afterwards, the default list and the newly read value provider list can be merged via `DDDValueProviderList.createMergedValueProviderList`.

Please note that when merging value provider lists, the lists are woven into each other. 
  However, specific profiles existing in one list cannot be overwritten by the other list.
  The lists can only extend each other.

To also override or remove built-in value providers, use the `ddd-custom` module (since v1.0.0) - see [Customisation with ddd-custom](#customisation-with-ddd-custom).

# Customisation with ddd-custom

The module `com.helger:ddd-custom` (since v1.0.0) maintains, validates and applies your own syntax list and value provider list.
The custom files use exactly the format of the built-in `ddd/syntaxes.xml` and `ddd/value-providers.xml` (the same 1.1 XML Schemas), so anything copied from the built-in files works as is.
Either file may be left out.

The custom syntax file is trusted code - see the security note in [Adding custom syntaxes](#adding-custom-syntaxes).

```java
final DDDCustomization aCustom = new DDDCustomization ()
    .setSyntaxResource (new FileSystemResource ("conf/custom-syntaxes.xml"))
    .setValueProviderResource (new FileSystemResource ("conf/custom-value-providers.xml"))
    .setConflictPolicy (EDDDConflictPolicy.CUSTOM_WINS)
    .removeSyntax ("zugferd1");

// Optional: check before use - all messages name the file, the syntax ID and the condition path
final ErrorList aErrors = new DDDCustomValidator ().validate (aCustom);

// Base defaults to the built-in lists
final DDDCustomResult aRes = DDDCustomizer.apply (aCustom);
final DocumentDetailsDeterminator aDDD = new DocumentDetailsDeterminator (aRes.getSyntaxList (),
                                                                          aRes.getValueProviderList ());
```

| Intent | How |
|--------|-----|
| Add a syntax | New `syntax` ID in the custom syntax file |
| Replace a built-in syntax | Same ID in the custom file + `CUSTOM_WINS`; the whole `syntax` element is replaced |
| Add a mapping | New `select`/`if` path in the custom value provider file |
| Override a built-in mapping | Same path + `CUSTOM_WINS`; listed `set` values win, unlisted values are kept, flags are united |
| Remove a syntax or mapping | `DDDCustomization.removeSyntax (id)` / `removeMapping (DDDMappingPath)` - the XML Schemas cannot express removal |
| Use only the custom files | `setBase (EDDDCustomBase.NONE)` |
| Layer several customizations | `setBaseSyntaxResource` / `setBaseValueProviderResource` with the output of `DDDCustomResult.writeEffective` |

Under the default conflict policy `FAIL`, the result is the same as with `createMergedSyntaxList` and `createMergedValueProviderList`.
Because flags are always united, a built-in flag can only be dropped by removing the mapping and adding it again.

Further classes:
* `DDDSyntaxListEditor` and `DDDValueProviderListEditor` read, edit and write the files on the generated JAXB classes. The value provider editor offers a flat "mapping row" view (`DDDMappingRow`, `DDDMappingPath`) over the `select`/`if` tree. XML comments are not kept when writing.
* `DDDCustomDeterminatorProvider` holds a `DocumentDetailsDeterminator` and rebuilds it when a custom file changes. The application calls `checkForChanges ()` from its own scheduler; on errors the last good determinator stays active.

# Maven usage

This project consists of three artifacts and a BOM.
Add the following to your `pom.xml` to use them, replacing `x.y.z` with the latest version:

```xml
<dependency>
  <groupId>com.helger</groupId>
  <artifactId>ddd</artifactId>
  <version>x.y.z</version>
</dependency>
```

```xml
<dependency>
  <groupId>com.helger</groupId>
  <artifactId>ddd-model</artifactId>
  <version>x.y.z</version>
</dependency>
```

Use `ddd-model` if you only need to carry or deserialize a `DocumentDetails` object that was determined elsewhere.
Use `ddd` if you need to determine a `DocumentDetails` object from an XML payload - it contains `ddd-model` as a transitive dependency.

```xml
<dependency>
  <groupId>com.helger</groupId>
  <artifactId>ddd-custom</artifactId>
  <version>x.y.z</version>
</dependency>
```

Use `ddd-custom` (since v1.0.0) if you need to maintain your own syntaxes or value providers, including overriding or removing built-in ones - it contains `ddd` as a transitive dependency.

Alternatively use the following code in your `dependencyManagement` section to use it as a BOM (since v0.9.4):

```xml
<dependency>
  <groupId>com.helger</groupId>
  <artifactId>ddd-bom</artifactId>
  <version>x.y.z</version>
  <type>pom</type>
  <scope>import</scope>
</dependency>
```

# News and noteworthy

v1.0.1 - work in progress
* Requires at least ph-commons 12.9.2
* Added the public constants `DDDVersion.BUILD_VERSION` and `DDDVersion.BUILD_TIMESTAMP`. The methods `DDDVersion.getVersionNumber ()` and `DDDVersion.getBuildTimestamp ()` are deprecated for removal
* `DDDVersion` now reads the version via `BuildVersionInfo` from ph-commons 12.9.2

v1.0.0 - 2026-12-11
* Requires Java 21 as the minimum version
* The switches over `EDDDSourceField` and `EDDDDeterminedField` in `DocumentDetailsDeterminator` are now checked for completeness by the compiler
* Documented that syntax files are trusted code, because their XPath expressions can read local files and URLs when Saxon is used
* Fixed `DocumentDetails.equals (null)` throwing a `NullPointerException`
* The XPath factory creation now falls back to the default JAXP factory on any `Throwable` when instantiating Saxon
* `DDDDocumentUnwrapperXHE` now also checks the namespace URI of the `Payloads`, `Payload` and `PayloadContent` elements
* `DocumentDetailsXMLHelper.getAsDocumentDetails` now trims all text values, both for the micro DOM and the W3C DOM variant
* Fixed some error messages and annotations
* `DDDGetterXPath` now guards the evaluation of the shared compiled XPath expression and the XPath factory with a lock, making concurrent document detail determination thread-safe
* `DDDGetterXPath` now returns the text content of a selected element without child elements, and reports an error for an element with child elements (previously `null` was returned for all elements)
* The top-level selects of `DDDValueProviderPerSyntax` are now sorted by source field, making the evaluation order deterministic
* `DocumentDetails` is now annotated as `@NotThreadSafe` instead of `@Immutable`, because `flags ()` and `wrappers ()` expose the mutable internal collections
* Added the new module `ddd-custom` to maintain, validate and apply custom syntax lists and value provider lists in the existing file formats, including overriding (conflict policy `CUSTOM_WINS`) and removing built-in entries, editors with a flat mapping row view, and an optional reloading `DocumentDetailsDeterminator` holder

v0.9.4 - 2026-11-15
* Added the new module `ddd-bom` as a Maven BOM (Bill of Materials) for all ddd artifacts

v0.9.3 - 2026-10-30
* Fixed the invalid ZUGFeRD 1.0 Extended Profile CustomizationID (`rn:ferd:...` instead of `urn:ferd:...`).
  See [#14](https://github.com/phax/ddd/issues/14) - thx @KbraBass
* Added support for the Peppol Logistics document types (release 1.3.1), mapped to the VESIDs `org.peppol.logistics:*:latest` of `phive-rules-peppol-logistics`.
  Added the new syntaxes `ubl2-receiptadvice`, `ubl2-transportationstatus`, `ubl2-transportationstatusrequest`, `ubl2-transportexecutionplan`, `ubl2-transportexecutionplanrequest`, `ubl2-waybill` and `ubl2-weightstatement`.
  Added value-provider entries for the Peppol Logistics Advanced Despatch Advice to `ubl2-despatchadvice` and for the Peppol Logistics Application Response to `ubl2-applicationresponse`.
  The Receipt Advice sender is the `DeliveryCustomerParty`, the Transport Execution Plan Request sender is the `TransportUserParty` and the Waybill sender is the `ConsignorParty`

v0.9.2 - 2026-10-26
* Fixed the swapped VESIDs of the OIOUBL Catalogue and Catalogue Deletion.
  See [#13](https://github.com/phax/ddd/issues/13) - thx @asger-weirsoee

v0.9.1 - 2026-10-22
* Requires ph-commons 12.5.2
* `DocumentDetailsDeterminator` now uses an `ILogHandler` natively: added `getLogHandler ()` and `setLogHandler (ILogHandler)`.
  The separate info, warning and error handler accessors (`getInfoHdl`, `setInfoHdl`, `getWarnHdl`, `setWarnHdl`, `getErrorHdl`, `setErrorHdl`) are deprecated

v0.9.0 - 2026-09-28
* Updated to peppol-commons 13.1.0
* Split the project into the two artifacts `com.helger:ddd-model` (containing `DocumentDetails`, `DocumentDetailsJsonHelper` and `DocumentDetailsXMLHelper`) and `com.helger:ddd` (containing everything else).
  `ddd-model` only requires `ph-xml`, `ph-json` and `edelivery-id`, so consumers that merely carry or deserialize a `DocumentDetails` no longer need `peppol-id`, `ph-jaxb`, `ph-jaxb-adapter` and `ph-xsds-xmldsig`.
  The artifact `com.helger:ddd` keeps its coordinates and its full functionality, and depends on `com.helger:ddd-model`, so existing users need no change
* Added a value-provider entry for the French CTC CDAR e-Invoicing Flux 2 lifecycle profile on the `cdar` syntax, mapping CustomizationID `urn.cpro.gouv.fr:1p0:CDV:einvoicingF2` to VESID `fr.ctc:cdar:latest`
* Added value-provider entries for EN 16931:2026 on the `cii`, `ubl2-invoice` and `ubl2-creditnote` syntaxes, mapping CustomizationID `urn:cen.eu:en16931:2026` to the new flag `IsEN16931-2026CIUS`.
  The CII entry pins `SyntaxVersion` to `D25A`, the UBL entries to `2.5`.
  No VESID is determined, because phive-rules contains no EN 16931:2026 validation rules yet

v0.8.10 - 2026-07-01
* Added new interface `IDDDDocumentUnwrappingCallback`
* Invoking the new callback interface on each unwrapping layer

v0.8.9 - 2026-06-03
* Added new overload `DDDSyntaxList.findMatchingSyntax (String, String)` to look up a syntax by namespace URI and local name without needing an XML `Element`.
  Returns `null` if either parameter is `null`

v0.8.8 - 2026-05-28
* Renamed the `cii-d16b` syntax to the version-neutral `cii` so each value-provider entry can pin its own CII release.
  See [#10](https://github.com/phax/ddd/issues/10) - thx @Jef-VDD
* Removed the manual `<set id="ProcessID">` overrides from all `cii` value-provider entries — the ProcessID is now extracted from the XML via the syntax's XPath, which lets downstream value-providers override it.
  See [#10](https://github.com/phax/ddd/issues/10)
* Added value-provider entries for the French CTC Extended-CTC-FR profile on the `cii`, `ubl2-invoice` and `ubl2-creditnote` syntaxes, mapping CustomizationID `urn:cen.eu:en16931:2017#conformant#urn.cpro.gouv.fr:1p0:extended-ctc-fr` to the `fr.ctc:extended-*:latest` VESIDs.
  The CII entry pins `SyntaxVersion` to `D22B`.
  See [#11](https://github.com/phax/ddd/issues/11) - thx @Jef-VDD
* Added support for the French CTC CDAR (Cross Domain Acknowledgement and Response D22B) syntax (`cdar`), detected via namespace `urn:un:unece:uncefact:data:standard:CrossDomainAcknowledgementAndResponse:100` and mapping CustomizationID `urn.cpro.gouv.fr:1p0:CDV:invoice` to VESID `fr.ctc:cdar:latest`.
  See [#11](https://github.com/phax/ddd/issues/11) - thx @Jef-VDD

v0.8.7 - 2026-05-13
* Added support for the Hungarian NAV Online Számla (OSA) syntaxes for InvoiceData and InvoiceAnnulment, versions 2.0 and 3.0 (`osa-invoice-data-2`, `osa-invoice-annulment-2`, `osa-invoice-data-3`, `osa-invoice-annulment-3`).
  Each version is detected via its unique target namespace and mapped to the corresponding `hu.gov.nav.osa:*` VESID

v0.8.6 - 2026-05-09
* Removed OSGI bundling
* Added support for the Polish KSeF FA(1), FA(2) and FA(3) syntaxes (`ksef-fa1`, `ksef-fa2`, `ksef-fa3`).
  Each KSeF schema version is detected via its unique target namespace and mapped to the corresponding `pl.ksef:ksef:*` VESID.
  See [#9](https://github.com/phax/ddd/issues/9) - thx @JDTm
* Added support for Peppol OM (Oman): new syntax `peppol-om-tdd` for the OM Tax Data Document, plus PINT OM Invoice/Credit Note (and Self-Billing variants) detection in the UBL Invoice and UBL Credit Note value providers
* Added support for Austrian ebInterface (versions 3.0, 3.0.2, 4.0, 4.1, 4.2, 4.3, 5.0, 6.0, 6.1).
  Each version is detected purely by its unique target namespace and mapped to the corresponding `at.ebinterface:invoice:*` VESID
* `DDDGetterXPath` now also evaluates literal-string XPath expressions (returning a constant value) as a fallback when the expression does not yield a node set

v0.8.5 - 2026-04-09
* Added new overload `DocumentDetailsDeterminator.findDocumentDetails(Element, Consumer<Element>)` that provides access to the effective (unwrapped) inner element via a consumer callback

v0.8.4 - 2026-04-09
* Added new interface `IDDDDocumentUnwrapper` for detecting and extracting payloads from envelope/wrapper formats
* Added built-in DOM-based unwrapper implementations `DDDDocumentUnwrapperSBDH` (for SBDH) and `DDDDocumentUnwrapperXHE` (for XHE) in package `com.helger.ddd.unwrap`
* Added `addUnwrapper` and `addDefaultUnwrappers` methods to `DocumentDetailsDeterminator` for registering unwrappers
* Unwrapping is recursive, so nested envelopes (e.g. SBDH wrapping XHE wrapping a business document) are supported
* Added new `wrappers` field to `DocumentDetails` (with JSON key `wrappers` and XML element `Wrapper`) to report which envelope types were detected

v0.8.3 - 2026-04-02
* Added support for Peppol ViDA Pilot TDD 1.0.0 syntax
* Added support for Peppol SK TDD 1.0.0 syntax

v0.8.2 - 2026-02-22
* Determined sender and receiver Participant ID are now `null`, if neither scheme nor value are present

v0.8.1 - 2025-12-13
* Added support for HR eRacun UBL Invoice and UBL Credit Note
* Added new syntax ID `peppol-tdd` for Peppol Tax Data Documents

v0.8.0 - 2025-11-16
* Updated to ph-commons 12.1.0
* Using JSpecify annotations

v0.7.2 - 2025-10-16
* Self Billing Invoice and Credit Note have now swapped sender and receiver.
  See [#6](https://github.com/phax/ddd/issues/6) - thx @thijsdeconinck

v0.7.1 - 2025-10-02
* Added support for Peppol SG BIS Order Balance V1
* Added support for Peppol SG BIS Billing Invoice and Credit Note.
  See [#3](https://github.com/phax/ddd/issues/3) - thx @3ehrtaufiqul
* Added support for Peppol PINT EU

v0.7.0 - 2025-09-02
* Fixed a problem with `DocumentDetailsDeterminator` and Peppol PINT document types.
  The API `(get|set)(DocType|Process)IDScheme` was replaced with `(get|set)(DocType|Process)IDSchemeDeterminator`.
  Backwards incompatible change.

v0.6.0 - 2025-08-26
* Requires Java 17 as the minimum version
* Updated to ph-commons 12.0.0
* Removed all deprecated methods marked for removal

v0.5.3 - 2025-06-24
* Updated to `ddd-syntaxes-1.1.xsd` allowing multiple `xpath` elements per `get` element (the first match wins)
* Added support for Peppol MLS
* Prefering the Party Legal Name for UBL Invoice and UBL Credit Note

v0.5.2 - 2025-03-31
* Added support for Peppol PINT AE

v0.5.1 - 2025-03-24
* Added support for Peppol BIS Self-Billing

v0.5.0 - 2025-01-28
* Added the mapping of the "ProcessID" field for the `ciid16b` syntax
* Added a new element `flag` into the Value Provider list to be able to classify document types
* Updated Value Provider XSD from 1.0 to 1.1
* Extracted classes `DocumentDetailsXMLHelper` and `DocumentDetailsJsonHelper`
* Moved the public XML element names from `DocumentDetails` to `DocumentDetailsXMLHelper`
* Added a reverse conversion from JSON and XML back to `DocumentDetails`
* Implemented `DocumentDetails.equals` and `hashCode`

v0.4.5 - 2025-01-08
* XRechnung Extension VESIDs were updated to match phive-rules 3.2.4
* XRechnung UBL CreditNote has no Extension document types

v0.4.4 - 2025-01-03
* Added support for Customization IDs of Factur-X 1.0.x and ZUGFeRD 2.x (requires phive-rules 3.2.3)

v0.4.3 - 2025-01-02
* Added support for the custom ZUGFeRD 1.0 syntax

v0.4.2 - 2024-12-10
* Fixed the process identifier for "EN 16931 CII"

v0.4.1 - 2024-12-05
* Fixed XRechnung 3.x CII VESID to use `3.0.2` instead of `3.0.1`
* Added support for plain EN 16931 CII detection
* Switched the pseudo version of all Peppol VESIDs from `latest` to `latest-active`
* Added the possibility to convert the `DocumentDetails` to a standard XML

v0.4.0 - 2024-09-13
* Added support for Peppol PINT A-NZ BIS (billing and self-billing)
* Fixed typo in VESID of "Peppol PINT Japan Credit Note"
* Added XML Schemas for syntax list and value providers - therefore requiring JAXB as a dependency

v0.3.2 - 2024-07-29
* Added "syntax ID" to `DocumentDetails`
* Added fatturaPA support.
  See [#1](https://github.com/phax/ddd/issues/1) - thx @jstaerk
* Added support for Peppol PINT A-NZ (billing and self-billing)
* Added support for Peppol PINT Japan
* Added support for Peppol PINT Malaysia
* Added support for Peppol PINT Singapore

v0.3.1 - 2024-07-04
* Added support to merge `DDDValueProviderList` objects via `createMergedValueProviderList`

v0.3.0 - 2024-04-06
* Extended syntax list
* Added Customization ID and Syntax Version into `DocumentDetails`
* Added detection of formats based on multiple conditions

v0.2.1 - 2024-02-06
* Fixed a typo in the Customization of the Peppol BIS Despatch Advice

v0.2.0 - 2024-01-18
* Split enum `EDDDField` into `EDDDSourceField` and `EDDDDeterminedField`
* Fixed error in XRechnung 2.2 VESIDs
* Made all `EDDDSourceField` items optional, except for CustomizationID
* Added support for Peppol EUSR and Peppol TSR
* Added the missing VESID for UBL Orders

v0.1.4 - 2024-01-08
* Extended syntax list - added UBL 2.x Application Response
* Added support for Peppol MLR
* Added support for Sender Country Code and Receiver Country Code fields 

v0.1.3 - 2023-12-06
* Fixed XRechnung 3.0 detection 
* Added support for XRechnung 1.2
* Added support for all XRechnung Extension versions

v0.1.2 - 2023-11-13
* Added new element `ProfileName`
* Extended value provider mapping for "UBL 2.x Order Response"
* Added builder to `DocumentDetails` class

v0.1.1 - 2023-11-13
* Extended syntax list - added "UBL 2.x Despatch Advice", "UBL 2.x Order" and "UBL 2.x Order Response"
* Improved customizability of `DocumentDetailsDeterminator`

v0.1.0 - 2023-09-19
* Initial version supporting the following syntaxes: "UBL 2.x Invoice", "UBL 2.x Credit Note" and "CII D16B"

---

My personal [Coding Styleguide](https://github.com/phax/meta/blob/master/CodingStyleguide.md) |
It is appreciated if you star the GitHub project if you like it.
