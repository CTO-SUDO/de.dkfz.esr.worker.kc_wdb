package de.dkfz.esr.worker.masterwdb.database;

/*-
 * #%L
 * KC WDB Worker
 * %%
 * Copyright (C) 2022 Deutsches Krebsforschungszentrum and other contributors, https://www.dkfz.de/
 * %%
 * SPDX-FileCopyrightText: 2022 Deutsches Krebsforschungszentrum and other contributors, https://www.dkfz.de/
 * SPDX-License-Identifier: MIT License
 *
 * For more Details see LICENSE.txt
 * #L%
 */

import static de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.BiomarkerDrugAssociations.BIOMARKER_DRUG_ASSOCIATIONS;
import static de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.Descriptions.DESCRIPTIONS;
import static de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.Drugs.DRUGS;
import static de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.Effects.EFFECTS;
import static de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.Overview.OVERVIEW;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import de.dkfz.esr.json_library.GsonHelper;
import de.dkfz.esr.kc_dto.dump_data_overview.OncoKBOverview;
import de.dkfz.esr.kc_dto.enums.BiomarkerDataTypeEnum;
import de.dkfz.esr.kc_dto.enums.DrugTypeEnum;
import de.dkfz.esr.kc_dto.enums.KnowledgeBaseEnum;
import de.dkfz.esr.kc_dto.enums.WDBStateEnum;
import de.dkfz.esr.kc_dto.kdb.WDB_BiomarkerDescription;
import de.dkfz.esr.kc_dto.kdb.WDB_Drug;
import de.dkfz.esr.kc_dto.kdb.WDB_DrugInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_Effect;
import de.dkfz.esr.kc_dto.kdb.WDB_EffectInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_Gene;
import de.dkfz.esr.kc_dto.kdb.WDB_Reference;
import de.dkfz.esr.kc_dto.oncokb.ArticleAbstract;
import de.dkfz.esr.kc_dto.oncokb.Drug;
import de.dkfz.esr.kc_dto.oncokb.IndicatorQueryResp;
import de.dkfz.esr.kc_dto.oncokb.IndicatorQueryTreatment;
import de.dkfz.esr.kc_dto.utility.UUIDv5Generator;
import de.dkfz.esr.transmissionlibrary.config.Proxy;
import de.dkfz.esr.transmissionlibrary.exceptions.ESRException;
import de.dkfz.esr.worker.masterwdb.config.Worker;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.pojos.BiomarkerDrugAssociations;
import de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.pojos.Descriptions;
import de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.pojos.Drugs;
import de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.pojos.Effects;
import de.dkfz.esr.worker.masterwdb.jooq.oncokb_api.tables.pojos.Overview;
import de.dkfz.esr.worker.masterwdb.utility.BiomarkerTagHelper;
import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Invocation;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Feature;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import org.apache.http.client.utils.URIBuilder;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.glassfish.jersey.apache.connector.ApacheConnectorProvider;
import org.glassfish.jersey.client.ClientConfig;
import org.glassfish.jersey.client.ClientProperties;
import org.glassfish.jersey.client.RequestEntityProcessing;
import org.glassfish.jersey.client.oauth2.OAuth2ClientSupport;
import org.glassfish.jersey.jackson.internal.jackson.jaxrs.json.JacksonJsonProvider;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

public class OncoKBAPIDatabaseService {

  private final DSLContext context;

  public OncoKBAPIDatabaseService() {
    DataSource ds = ServerConfig.get().getOncoKBDS();
    Worker config = ServerConfig.get().getConfig();
    this.context = DSL
        .using(ds, SQLDialect.valueOf(config.getDatabases().getOncoKB().getDialect()));
  }

  public List<String> getActionableGenesFromOncoKB() {
    return context.selectDistinct(BIOMARKER_DRUG_ASSOCIATIONS.GENE)
        .from(BIOMARKER_DRUG_ASSOCIATIONS)
        .fetchInto(String.class);
  }

  public void getOncoKBDataFromDB() throws ESRException {
    List<BiomarkerDrugAssociations> db_data = context.selectDistinct(
            BIOMARKER_DRUG_ASSOCIATIONS.GENE, BIOMARKER_DRUG_ASSOCIATIONS.ALTERATION,
            BIOMARKER_DRUG_ASSOCIATIONS.CANCER_TYPES).from(BIOMARKER_DRUG_ASSOCIATIONS)
        .fetchInto(BiomarkerDrugAssociations.class);
    clearOncoKBDatabase();
    Type responseType = new TypeToken<IndicatorQueryResp>() {
    }.getType();
    Gson gson = GsonHelper.get().getNewGson();
    for (BiomarkerDrugAssociations bda : db_data) {
      String response = sendRequest(bda.getGene().replace(" ", "%20"),
          bda.getAlteration().replace(" ", "%20").replace(",", "%2C").replace("/", "%2F"),
          bda.getCancerTypes().replace(" ", "%20").replace(",", "%2C").replace(";", "%3B")
              .replace("/", "%2F"));
      saveOncoKBDataset(bda.getGene(), bda.getAlteration(), bda.getCancerTypes(),
          gson.fromJson(response, responseType));
    }
    int genes = (int) db_data.stream().map(BiomarkerDrugAssociations::getGene).distinct().count();
    int drugs = context.selectDistinct(DRUGS.DRUG).from(DRUGS).fetch().size();
    int effects = context.selectDistinct(EFFECTS.EFFECT).from(EFFECTS).fetch().size();
    context.insertInto(OVERVIEW)
        .columns(OVERVIEW.EXPORT_ID, OVERVIEW.EXPORT_DATE, OVERVIEW.TIMESTAMP,
            OVERVIEW.EXPORT_NUMBER_OF_DRUGS, OVERVIEW.EXPORT_NUMBER_OF_EFFECTS,
            OVERVIEW.EXPORT_NUMBER_OF_GENES)
        .values(UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
                Overview.class + "New overview" + genes + drugs + effects + LocalDateTime.now()),
            LocalDateTime.now(), LocalDateTime.now(), drugs, effects, genes)
        .onConflictDoNothing().execute();
  }

  public OncoKBOverview getOncoKBOverview() {
    Overview ov = context.selectFrom(OVERVIEW).orderBy(OVERVIEW.EXPORT_DATE.desc()).limit(1)
        .fetchOneInto(Overview.class);
    if (ov != null) {
      return new OncoKBOverview(ov.getExportNumberOfEffects(), ov.getExportNumberOfGenes(),
          ov.getExportNumberOfDrugs(), ov.getExportDate());
    } else {
      return new OncoKBOverview(0, 0, 0, LocalDateTime.now());
    }
  }

  public List<WDB_Gene> getGenes() {
    List<WDB_Gene> genes = new ArrayList<>();
    List<String> genesFromDrugs = context.selectDistinct(DRUGS.GENE).from(DRUGS)
        .fetchInto(String.class);
    List<String> geneFromEffects = context.selectDistinct(EFFECTS.GENE).from(EFFECTS)
        .fetchInto(String.class);
    List<Descriptions> descriptions = context.selectFrom(DESCRIPTIONS)
        .fetchInto(Descriptions.class);

    for (String g : genesFromDrugs) {
      if (genes.stream().noneMatch(a -> a.getGene().equals(g))) {
        WDB_Gene gene = new WDB_Gene(g, new ArrayList<>(),
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        genes.add(gene);
      }
    }

    for (String g : geneFromEffects) {
      if (genes.stream().noneMatch(a -> a.getGene().equals(g))) {
        WDB_Gene gene = new WDB_Gene(g, new ArrayList<>(),
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        genes.add(gene);
      }
    }

    for (Descriptions d : descriptions) {
      UUID description_id = de.dkfz.esr.kc_dto.utility.UUIDv5Generator.nameUUIDFromNamespaceAndString(
          de.dkfz.esr.kc_dto.utility.UUIDv5Generator.NAMESPACE_OID,
          WDB_BiomarkerDescription.class + d.getGene() + d.getType() + d.getDescription()
              + "OncoKB_API_DATA" + KnowledgeBaseEnum.ONCOKB);
      if (genes.stream().anyMatch(a -> a.getGene().equals(d.getGene()))) {
        genes.stream().filter(a -> a.getGene().equals(d.getGene())).findFirst().ifPresent(
            g -> g.getGene_descriptions().add(new WDB_BiomarkerDescription(
                description_id, description_id, null, null,
                d.getGene(), BiomarkerTagHelper.getTagsForDescriptionType(d.getType()),
                d.getDescription(), null, null,
                KnowledgeBaseEnum.ONCOKB.toString(), new ArrayList<>(), "System",
                WDBStateEnum.EXTERNAL, BiomarkerDataTypeEnum.MBM, d.getType(),
                "OncoKB" + ((d.getLastUpdate() != null && d.getVersion() != null) ?
                    " (Last Update of Biomarker " + d.getGene() + ": " + d.getLastUpdate()
                        .format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) + ", Version: "
                        + d.getVersion() + ")" : ""), "", LocalDateTime.now(), "System",
                LocalDateTime.now(), null, false
            )));
      } else {
        WDB_BiomarkerDescription bm_desc = new WDB_BiomarkerDescription(
            description_id, description_id, null, null,
            d.getGene(), BiomarkerTagHelper.getTagsForDescriptionType(d.getType()),
            d.getDescription(), null, null,
            KnowledgeBaseEnum.ONCOKB.toString(), new ArrayList<>(), "System",
            WDBStateEnum.EXTERNAL, BiomarkerDataTypeEnum.MBM, d.getType(),
            "OncoKB" + ((d.getLastUpdate() != null && d.getVersion() != null) ?
                " (Last Update of Biomarker " + d.getGene() + ": " + d.getLastUpdate()
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) + ", Version: "
                    + d.getVersion() + ")" : ""), "", LocalDateTime.now(), "System",
            LocalDateTime.now(), null, false
        );
        WDB_Gene gene = new WDB_Gene(d.getGene(), new ArrayList<>(),
            new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        gene.getGene_descriptions().add(bm_desc);
        genes.add(gene);
      }
    }

    return genes;
  }

  public List<WDB_DrugInformation> getDrugs() throws ESRException {
    List<WDB_DrugInformation> drugs = new ArrayList<>();
    List<Drugs> drugsFromDB = context.selectFrom(DRUGS).fetchInto(Drugs.class);
    for (Drugs d : drugsFromDB) {
      UUID drug_info_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
          UUIDv5Generator.NAMESPACE_OID,
          WDB_DrugInformation.class + d.getGene() + d.getAlteration() + d.getDrug()
              + d.getLevelOfEvidence()
              + d.getEvidenceText() + d.getEntity() + d.getPrescriptionInformation()
              + d.getEffectOfDrug() + Arrays.toString(
              d.getPmids()) + Arrays.toString(d.getAbstracts())
              + "OncoKB_API_DATA" + KnowledgeBaseEnum.ONCOKB);
      List<WDB_Reference> references = new ArrayList<>();
      for (String ref : d.getPmids()) {
        UUID ref_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
            WDB_Reference.class + ref + d.getGene() + "PubMed" + d.getAlteration() + d.getDrug()
                + d.getLevelOfEvidence()
                + "OncoKB_API_DATA" + KnowledgeBaseEnum.ONCOKB);
        references.add(
            new WDB_Reference(ref_id, "PMID: " + ref.trim(), "PubMed",
                KnowledgeBaseEnum.ONCOKB.toString(),
                "PMID: " + ref.trim(), "", "", "",
                "https://pubmed.ncbi.nlm.nih.gov/" + ref.trim() + "/", null, null, "",
                WDBStateEnum.EXTERNAL, "System", LocalDateTime.now()));
      }
      for (String ref : d.getAbstracts()) {
        UUID ref_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
            WDB_Reference.class + ref + d.getGene() + "Abstract" + d.getAlteration() + d.getDrug()
                + d.getLevelOfEvidence()
                + "OncoKB_API_DATA" + KnowledgeBaseEnum.ONCOKB);
        String name = ref.split(" \\(")[0];
        String url = ref.split(" \\(")[1];
        references.add(
            new WDB_Reference(ref_id, name, "PubMed", KnowledgeBaseEnum.ONCOKB.toString(),
                name, "", "", "", url, null, null, "", WDBStateEnum.EXTERNAL, "System",
                LocalDateTime.now()));
      }
      drugs.add(new WDB_DrugInformation(
              drug_info_id, drug_info_id, null, null,
              BiomarkerTagHelper.getTagsForAlteration(d.getAlteration()),
              d.getLevelOfEvidence(), null, KnowledgeBaseEnum.ONCOKB.toString(), d.getEvidenceText(),
              WDBStateEnum.EXTERNAL,
              KnowledgeBaseEnum.ONCOKB.toString(),
              d.getEffectOfDrug(),
              d.getPrescriptionInformation(),
              new WDB_Drug(DrugTypeEnum.UNKNOWN,
                      d.getDrug().replace("[", "").replace("]", "")
                          .replace(",", " +")),
              null, references, BiomarkerDataTypeEnum.MBM, d.getAlteration(), d.getEntity(), "System",
              d.getGene(), null, true, true, true, d.getEvidenceText(),
              "OncoKB" + ((d.getLastUpdate() != null && d.getVersion() != null) ?
                      " (Last Update of Biomarker " + d.getGene() + " + " + d.getAlteration() + ": "
                  + d.getLastUpdate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                  + ", Version: " + d.getVersion() + ")" : ""), "",
          LocalDateTime.now(), null, "System", LocalDateTime.now(), null, false));
    }
    return drugs;
  }

  public List<WDB_EffectInformation> getEffects() {
    List<WDB_EffectInformation> effects = new ArrayList<>();
    List<Effects> effectsFromDB = context.selectFrom(EFFECTS).fetchInto(Effects.class);
    for (Effects e : effectsFromDB) {
      UUID effect_info_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
          de.dkfz.esr.kc_dto.utility.UUIDv5Generator.NAMESPACE_OID,
          WDB_EffectInformation.class + e.getGene() + e.getAlteration() + e.getEffect()
              + e.getType()
              + Arrays.toString(e.getPmids())
              + Arrays.toString(e.getAbstracts())
              + "OncoKB_API_DATA" + KnowledgeBaseEnum.ONCOKB);
      List<WDB_Reference> references = new ArrayList<>();
      for (String ref : e.getPmids()) {
        UUID ref_id = UUID.nameUUIDFromBytes(
            (WDB_Reference.class + ref + e.getGene() + e.getAlteration() + e.getEffect()
                + e.getType() + "PubMed"
                + "OncoKB_API_DATA" + KnowledgeBaseEnum.ONCOKB).getBytes());
        references.add(
            new WDB_Reference(ref_id, "PMID: " + ref.trim(), "PubMed",
                KnowledgeBaseEnum.ONCOKB.toString(),
                "PMID: " + ref.trim(), "", "", "",
                "https://pubmed.ncbi.nlm.nih.gov/" + ref.trim() + "/", null, null, "",
                WDBStateEnum.EXTERNAL, "System", LocalDateTime.now()));
      }
      for (String ref : e.getAbstracts()) {
        UUID ref_id = UUID.nameUUIDFromBytes(
            (WDB_Reference.class + ref + e.getGene() + e.getAlteration() + e.getEffect()
                + e.getType() + "Abstract"
                + "OncoKB_API_DATA" + KnowledgeBaseEnum.ONCOKB).getBytes());
        String name = ref.split(" \\(")[0];
        String url = ref.split(" \\(")[1];
        references.add(
            new WDB_Reference(ref_id, name, "PubMed", KnowledgeBaseEnum.ONCOKB.toString(),
                name, "", "", "", url, null, null, "", WDBStateEnum.EXTERNAL, "System",
                LocalDateTime.now()));
      }
      effects.add(
          new WDB_EffectInformation(
              effect_info_id, effect_info_id, null, null,
              BiomarkerTagHelper.getTagsForAlteration(e.getAlteration()), null, null,
              BiomarkerDataTypeEnum.MBM,
              e.getAlteration(),
              e.getGene(),
              null, true, true,
              WDBStateEnum.EXTERNAL,
              KnowledgeBaseEnum.ONCOKB.toString(),
              new WDB_Effect(e.getType(), e.getEffect()),
              references,
              "System",
              "OncoKB" + ((e.getLastUpdate() != null && e.getVersion() != null) ?
                  " (Last Update of Biomarker " + e.getGene() + " + " + e.getAlteration() + ": "
                      + e.getLastUpdate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
                      + ", Version: " + e.getVersion() + ")" : ""), "",
              LocalDateTime.now(), "System", LocalDateTime.now(), null, false
          ));
    }
    return effects;
  }

  private void clearOncoKBDatabase() {
    context.truncate(EFFECTS).execute();
    context.truncate(DESCRIPTIONS).execute();
    context.truncate(DRUGS).execute();
  }

  private void saveOncoKBDataset(String gene, String alterations, String entity,
      IndicatorQueryResp dataset) {
    DateTimeFormatter formatter = DateTimeFormatter.ofPattern("MM/dd/yyyy");
    LocalDateTime lastUpdate =
        dataset.getLastUpdate() != null ? LocalDate.parse(dataset.getLastUpdate(), formatter)
            .atStartOfDay() : null;
    for (String alteration : alterations.split(",")) {
      alteration = alteration.trim();
//Oncogenic
      if (dataset.getOncogenic() != null && !dataset.getOncogenic().isEmpty()) {
        context.insertInto(EFFECTS)
            .columns(EFFECTS.GENE, EFFECTS.ALTERATION, EFFECTS.TYPE, EFFECTS.EFFECT,
                EFFECTS.ABSTRACTS, EFFECTS.PMIDS, EFFECTS.LAST_UPDATE, EFFECTS.VERSION)
            .values(gene, alteration, "Oncogenicity", dataset.getOncogenic(), new String[0],
                new String[0], lastUpdate, dataset.getDataVersion()).onConflictDoNothing()
            .execute();
      }
      //Mutation effect
      if (dataset.getMutationEffect() != null
          && dataset.getMutationEffect().getKnownEffect() != null && !dataset.getMutationEffect()
          .getKnownEffect().isEmpty()) {
        List<String> abstracts = new ArrayList<>();
        List<String> pmids = new ArrayList<>();
        if (dataset.getMutationEffect().getCitations() != null) {
          if (dataset.getMutationEffect().getCitations().getAbstracts() != null) {
            for (ArticleAbstract aa : dataset.getMutationEffect().getCitations().getAbstracts()) {
              abstracts.add(aa.get_abstract() + " (" + aa.getLink() + ")");
            }
          }
          if (dataset.getMutationEffect().getCitations().getPmids() != null) {
            pmids = dataset.getMutationEffect().getCitations().getPmids();
          }
        }
        context.insertInto(EFFECTS)
            .columns(EFFECTS.GENE, EFFECTS.ALTERATION, EFFECTS.TYPE, EFFECTS.EFFECT,
                EFFECTS.ABSTRACTS, EFFECTS.PMIDS, EFFECTS.LAST_UPDATE, DESCRIPTIONS.VERSION)
            .values(gene, alteration, "Mutation Effect",
                dataset.getMutationEffect().getKnownEffect().replace("function", "Function"),
                abstracts.toArray(new String[0]), pmids.toArray(new String[0]), lastUpdate,
                dataset.getDataVersion()).onConflictDoNothing()
            .execute();
      }
      // Prognostic summary
      if (dataset.getPrognosticSummary() != null && !dataset.getPrognosticSummary().isEmpty()) {
        context.insertInto(DESCRIPTIONS)
            .columns(DESCRIPTIONS.GENE, DESCRIPTIONS.TYPE, DESCRIPTIONS.DESCRIPTION,
                DESCRIPTIONS.LAST_UPDATE, DESCRIPTIONS.VERSION)
            .values(gene, "Prognostic Summary", dataset.getPrognosticSummary(), lastUpdate,
                dataset.getDataVersion())
            .onConflictDoNothing().execute();
      }
// Description
      if (dataset.getGeneSummary() != null && !dataset.getPrognosticSummary().isEmpty()) {
        context.insertInto(DESCRIPTIONS)
            .columns(DESCRIPTIONS.GENE, DESCRIPTIONS.TYPE, DESCRIPTIONS.DESCRIPTION,
                DESCRIPTIONS.LAST_UPDATE, DESCRIPTIONS.VERSION)
            .values(gene, "Gene Summary", dataset.getGeneSummary(), lastUpdate,
                dataset.getDataVersion()).onConflictDoNothing().execute();
      }
      //Diagnostic summary
      if (dataset.getGeneSummary() != null && !dataset.getDiagnosticSummary().isEmpty()) {
        context.insertInto(DESCRIPTIONS)
            .columns(DESCRIPTIONS.GENE, DESCRIPTIONS.TYPE, DESCRIPTIONS.DESCRIPTION,
                DESCRIPTIONS.LAST_UPDATE, DESCRIPTIONS.VERSION)
            .values(gene, "Diagnostic Summary", dataset.getDiagnosticSummary(), lastUpdate,
                dataset.getDataVersion())
            .onConflictDoNothing().execute();
      }
// Drugs
      if (dataset.getTreatments() != null) {
        for (IndicatorQueryTreatment treatment : dataset.getTreatments()) {
          List<String> abstracts = new ArrayList<>();
          List<String> pmids = new ArrayList<>();
          if (treatment.getAbstracts() != null) {
            for (ArticleAbstract aa : treatment.getAbstracts()) {
              abstracts.add(aa.get_abstract() + " (" + aa.getLink() + ")");
            }
          }
          if (treatment.getPmids() != null) {
            pmids = treatment.getPmids();
          }
          List<String> drugs = new ArrayList<>();
          if (treatment.getDrugs() != null) {
            for (Drug drug : treatment.getDrugs()) {
              drugs.add(drug.getDrugName());
            }
            StringBuilder prescription = new StringBuilder();
            for (String p : treatment.getApprovedIndications()) {
              if (prescription.length() == 0) {
                prescription = new StringBuilder(p);
              } else {
                prescription.append("; ").append(p);
              }
            }

            context.insertInto(DRUGS)
                .columns(DRUGS.GENE, DRUGS.ALTERATION, DRUGS.ENTITY, DRUGS.DRUG,
                        DRUGS.LEVEL_OF_EVIDENCE,
                        DRUGS.EVIDENCE_TEXT, DRUGS.EFFECT_OF_DRUG,
                        DRUGS.PRESCRIPTION_INFORMATION, DRUGS.ABSTRACTS, DRUGS.PMIDS, DRUGS.LAST_UPDATE,
                        DRUGS.VERSION)
                .values(gene, alteration, entity, drugs.toString(),
                        treatment.getLevel() != null && !treatment.getLevel().equals("NO")
                                ? treatment.getLevel().replace("LEVEL_", "") : "",
                        treatment.getDescription(),
                        "",
                        prescription.toString(), abstracts.toArray(new String[0]),
                        pmids.toArray(new String[0]), lastUpdate, dataset.getDataVersion())
                .onConflictDoNothing().execute();
          }
        }
      }
    }
  }


  protected ClientConfig getClientConfigWithProxy(String proxyHost, Integer proxyPort,
      String username,
      String password) throws IOException, URISyntaxException {
    ClientConfig config = new ClientConfig();
    config.connectorProvider(new ApacheConnectorProvider());
    config.register(JacksonJsonProvider.class);
    config.property(ClientProperties.REQUEST_ENTITY_PROCESSING, RequestEntityProcessing.BUFFERED);
    Feature bearerToken = OAuth2ClientSupport.feature(
        ServerConfig.get().getConfig().getDatabases().getOncoKB().getBearer_token());
    config.register(bearerToken);

    URIBuilder builder = new URIBuilder();
    builder.setScheme("http");
    builder.setHost(proxyHost);
    builder.setPort(proxyPort);
    URL url = builder.build().toURL();
    config.property(ClientProperties.PROXY_URI, url.toURI());
    if (username != null && !username.isEmpty()) {
      config.property(ClientProperties.PROXY_USERNAME, username);
    }
    if (password != null && !password.isEmpty()) {
      config.property(ClientProperties.PROXY_PASSWORD, password);
    }
    return config;
  }

  protected ClientConfig getClientConfigWithProxy(Proxy proxy)
      throws IOException, URISyntaxException {
    if (proxy == null || proxy.getHttps() == null || proxy.getHttps().getUrl() == null
        || proxy.getHttps().getUrl().getHost() == null || proxy.getHttps().getUrl().getHost()
        .isEmpty()) {
      ClientConfig config = new ClientConfig();
      config.property(ClientProperties.REQUEST_ENTITY_PROCESSING, RequestEntityProcessing.BUFFERED);
      config.register(JacksonJsonProvider.class);
      Feature bearerToken = OAuth2ClientSupport.feature(
          ServerConfig.get().getConfig().getDatabases().getOncoKB().getBearer_token());
      config.register(bearerToken);
      return config;
    } else {
      return getClientConfigWithProxy(proxy.getHttps().getUrl().getHost(),
          proxy.getHttps().getUrl().getPort(), proxy.getHttps().getUsername(),
          proxy.getHttps().getPassword());
    }
  }

  protected WebTarget getWebTarget(Proxy proxy) throws ESRException {
    try {
      Client client = ClientBuilder.newClient(getClientConfigWithProxy(proxy));
      return client.target(
          "https://www.oncokb.org/api/v1/annotate/mutations/byProteinChange");
    } catch (Exception e) {
      throw new ESRException("Can not build connection.");
    }
  }

  protected Response getResponseGET(String hugoSymbol, String alteration, String tumorType)
      throws Exception {
    WebTarget target;
    try {
      target = getWebTarget(ServerConfig.get().getProxy()).queryParam("hugoSymbol", hugoSymbol)
          .queryParam("alteration", alteration).queryParam("tumorType", tumorType);
    } catch (Exception e) {
      throw new ESRException("Error initializing web target.", e);
    }

    Invocation.Builder invocationBuilder
        = target.request(MediaType.APPLICATION_JSON);
    return invocationBuilder.get();
  }


  public String sendRequest(String hugoSymbol, String alteration, String tumorType)
      throws ESRException {
    try {
      Response response = getResponseGET(hugoSymbol, alteration, tumorType);
      if (!(response.getStatus() == 202 || response.getStatus() == 200)) {
				throw new ESRException("Request returned with code " + response.getStatus() + ".");
      } else {
        return response.readEntity(String.class);
      }
    } catch (Exception e) {
      throw new ESRException("Error while calling oncokb", e);
    }
  }
}
