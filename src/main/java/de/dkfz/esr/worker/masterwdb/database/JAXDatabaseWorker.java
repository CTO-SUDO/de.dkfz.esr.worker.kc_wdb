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

import static de.dkfz.esr.worker.masterwdb.jooq.jax.tables.JaxDrugInformations.JAX_DRUG_INFORMATIONS;
import static de.dkfz.esr.worker.masterwdb.jooq.jax.tables.JaxEffectInformation.JAX_EFFECT_INFORMATION;
import static de.dkfz.esr.worker.masterwdb.jooq.jax.tables.JaxEffectInformationReference.JAX_EFFECT_INFORMATION_REFERENCE;
import static de.dkfz.esr.worker.masterwdb.jooq.jax.tables.JaxGene.JAX_GENE;

import de.dkfz.esr.kc_dto.dump_data_overview.JAXOverview;
import de.dkfz.esr.kc_dto.enums.BiomarkerDataTypeEnum;
import de.dkfz.esr.kc_dto.enums.DrugTypeEnum;
import de.dkfz.esr.kc_dto.enums.GeneSourceEnum;
import de.dkfz.esr.kc_dto.enums.KnowledgeBaseEnum;
import de.dkfz.esr.kc_dto.enums.WDBStateEnum;
import de.dkfz.esr.kc_dto.kdb.GeneId;
import de.dkfz.esr.kc_dto.kdb.WDB_BiomarkerDescription;
import de.dkfz.esr.kc_dto.kdb.WDB_Drug;
import de.dkfz.esr.kc_dto.kdb.WDB_DrugInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_Effect;
import de.dkfz.esr.kc_dto.kdb.WDB_EffectInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_Gene;
import de.dkfz.esr.kc_dto.kdb.WDB_Reference;
import de.dkfz.esr.kc_dto.utility.UUIDv5Generator;
import de.dkfz.esr.worker.masterwdb.config.Worker;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import de.dkfz.esr.worker.masterwdb.jooq.jax.Tables;
import de.dkfz.esr.worker.masterwdb.jooq.jax.tables.pojos.JaxDrugInformations;
import de.dkfz.esr.worker.masterwdb.jooq.jax.tables.pojos.JaxEffectInformation;
import de.dkfz.esr.worker.masterwdb.jooq.jax.tables.pojos.JaxEffectInformationReference;
import de.dkfz.esr.worker.masterwdb.jooq.jax.tables.pojos.JaxGene;
import de.dkfz.esr.worker.masterwdb.jooq.jax.tables.pojos.NewestExportWithData;
import de.dkfz.esr.worker.masterwdb.jooq.jax.tables.pojos.Overview;
import de.dkfz.esr.worker.masterwdb.utility.BiomarkerTagHelper;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

/**
 * Created on 12.07.21 @author Janina Ferencik (student).
 */
public class JAXDatabaseWorker {

	private final DSLContext context;

	public JAXDatabaseWorker() {
		DataSource ds = ServerConfig.get().getJAXDS();
		Worker config = ServerConfig.get().getConfig();
		this.context = DSL.using(ds, SQLDialect.valueOf(config.getDatabases().getJax().getDialect()));
	}

	public List<WDB_Gene> getGenes() {
		List<WDB_Gene> genes = new ArrayList<>();
		List<JaxGene> jaxGenes = context
				.selectDistinct(JAX_GENE.GENE_SYMBOL, JAX_GENE.ID, JAX_GENE.ENTREZ_ID, JAX_GENE.DESCRIPTION,
						JAX_GENE.SYNONYMS, JAX_GENE.UPDATE_DATE, JAX_GENE.CREATE_DATE)
				.from(JAX_GENE)
				.fetchInto(JaxGene.class);
		for (JaxGene jaxGene : jaxGenes) {
			List<GeneId> jaxGeneIds = new ArrayList<>();
			if (jaxGene.getId() != null) {
				jaxGeneIds.add(new GeneId(jaxGene.getId().toString(), GeneSourceEnum.JAX.toString()));
			}
			if (jaxGene.getEntrezId() != null) {
				jaxGeneIds.add(
						new GeneId(jaxGene.getEntrezId().toString(), GeneSourceEnum.ENTREZ.toString()));
			}
			List<WDB_BiomarkerDescription> geneDescriptions = new ArrayList<>();
			if (jaxGene.getDescription() != null && !jaxGene.getDescription().isEmpty()) {
				UUID description_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
						UUIDv5Generator.NAMESPACE_OID,
						WDB_BiomarkerDescription.class + jaxGene.getDescription() + jaxGene.getGeneSymbol()
								+ "JAX_GENE" + KnowledgeBaseEnum.JAX);
				geneDescriptions.add(new WDB_BiomarkerDescription(
						description_id, description_id, null, null, jaxGene.getGeneSymbol(),
						BiomarkerTagHelper.getTagsForDescriptionType("Gene Description"),
						jaxGene.getDescription(), null, null, KnowledgeBaseEnum.JAX.toString(),
						new ArrayList<>(),
						"System", WDBStateEnum.EXTERNAL, BiomarkerDataTypeEnum.MBM, "Gene Description",
						"CKB-JAX", "", LocalDateTime.now(), "System", LocalDateTime.now(), null, false));
			}
			if (jaxGene.getSynonyms() != null && !jaxGene.getSynonyms().isEmpty()) {
				UUID synonyms_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
						UUIDv5Generator.NAMESPACE_OID,
						WDB_BiomarkerDescription.class + jaxGene.getSynonyms() + jaxGene.getGeneSymbol()
								+ "JAX_GENE" + KnowledgeBaseEnum.JAX);
				geneDescriptions.add(
						new WDB_BiomarkerDescription(synonyms_id, synonyms_id, null, null,
								jaxGene.getGeneSymbol(),
								BiomarkerTagHelper.getTagsForDescriptionType("Gene Synonyms"),
								jaxGene.getSynonyms(), null, null,
								KnowledgeBaseEnum.JAX.toString(), new ArrayList<>(), "System",
								WDBStateEnum.EXTERNAL, BiomarkerDataTypeEnum.MBM, "Gene Synonyms",
								"CKB-JAX" + ((jaxGene.getUpdateDate() != null || jaxGene.getCreateDate() != null) ?
										" ("
												+ ((jaxGene.getCreateDate() != null) ? "Creation Date: "
												+ jaxGene.getCreateDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
												: "")
												+ ((jaxGene.getUpdateDate() != null) ? " / Update Date: "
												+ jaxGene.getUpdateDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
												: "")
												+ ")" : ""), "",
								LocalDateTime.now(), "System", LocalDateTime.now(), null, false)
				);
			}
			genes.add(
					new WDB_Gene(
							jaxGene.getGeneSymbol().equals("MSI") ? "MSIsensor" : jaxGene.getGeneSymbol(),
							jaxGeneIds, geneDescriptions, new ArrayList<>(),
							new ArrayList<>()));
		}
		return genes;
	}

	public List<WDB_DrugInformation> getDrugInformations() {
		List<WDB_DrugInformation> drug_informations = new ArrayList<>();
		List<JaxDrugInformations> jaxDrugInformations = context
				.selectDistinct(JAX_DRUG_INFORMATIONS.GENE1, JAX_DRUG_INFORMATIONS.GENE2,
						JAX_DRUG_INFORMATIONS.ALTERATION, JAX_DRUG_INFORMATIONS.ENTITY,
						JAX_DRUG_INFORMATIONS.DRUG,
						JAX_DRUG_INFORMATIONS.EFFECT, JAX_DRUG_INFORMATIONS.LEVEL_OF_EVIDENCE,
						JAX_DRUG_INFORMATIONS.EVIDENCE_TEXT, JAX_DRUG_INFORMATIONS.REFERENCE,
						JAX_DRUG_INFORMATIONS.TITLE, JAX_DRUG_INFORMATIONS.URL, JAX_DRUG_INFORMATIONS.AUTHORS,
						JAX_DRUG_INFORMATIONS.JOURNAL, JAX_DRUG_INFORMATIONS.PUBLICATIONDATE,
						JAX_DRUG_INFORMATIONS.UPDATE_DATE, JAX_DRUG_INFORMATIONS.CREATE_DATE)
				.from(JAX_DRUG_INFORMATIONS).where(JAX_DRUG_INFORMATIONS.DRUG.isNotNull())
				.fetchInto(JaxDrugInformations.class);
		for (JaxDrugInformations jaxDrugInformation : jaxDrugInformations) {
			UUID id = UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
					WDB_DrugInformation.class + jaxDrugInformation.getGene1()
							+ jaxDrugInformation.getGene2() + jaxDrugInformation.getEffect()
							+ jaxDrugInformation.getLevelOfEvidence() + jaxDrugInformation.getEvidenceText()
							+ jaxDrugInformation.getEntity()
							+ jaxDrugInformation.getAlteration() + jaxDrugInformation.getDrug()
							+ "JAX_DRUG_INFORMATIONS" + KnowledgeBaseEnum.JAX);
			WDB_DrugInformation newDrugInformation;
			if (drug_informations.stream().anyMatch(a -> a.getId().equals(id))) {
				newDrugInformation = drug_informations.stream().filter(a -> a.getId().equals(id))
						.findFirst().orElse(null);
			} else {
				String alteration = jaxDrugInformation.getAlteration().equals("amp") ? "Amplification"
						: jaxDrugInformation.getAlteration()
								.replace(" ins", " Insertion")
								.replace(" del", " Deletion")
								.replace("fusion", "Fusion")
								.replace("LOH", "Loss-of-function")
								.replace("high", "High")
								.replace("low", "Low")
								.replace("loss", "Loss")
								.replace("mutant", "Mutation").replace("positive", "Positive")
								.replace("negative", "Negative")
								.replace("rearrange", "Rearrangement").replace("unknown", "Unknown")
								.replace("wild-type", "Wild type").replace("dec exp", "Decreased Expression")
								.replace("over exp", "Overexpression");
				newDrugInformation = new WDB_DrugInformation(
						id, id, null, null,
						BiomarkerTagHelper.getTagsForAlteration(jaxDrugInformation.getGene1() != null ? (
								jaxDrugInformation.getGene1().contains("MSI") ? "MSI"
										: (jaxDrugInformation.getGene1().contains("TMB") ? "TMB" : alteration))
								: alteration),
						jaxDrugInformation.getLevelOfEvidence().replace(" (CKB-JAX)", ""), null,
						KnowledgeBaseEnum.JAX.toString(), null,
						WDBStateEnum.EXTERNAL,
						KnowledgeBaseEnum.JAX.toString(), jaxDrugInformation.getEffect() != null ?
						jaxDrugInformation.getEffect().substring(0, 1).toUpperCase()
								+ jaxDrugInformation.getEffect().substring(1) : "", "",
						new WDB_Drug(DrugTypeEnum.UNKNOWN, jaxDrugInformation.getDrug()), null,
						new ArrayList<>(),
						jaxDrugInformation.getGene1().contains("MSI") || jaxDrugInformation.getGene1()
								.contains("TMB") ? BiomarkerDataTypeEnum.IBM
								: BiomarkerDataTypeEnum.MBM, alteration,
						jaxDrugInformation.getEntity() != null ?
								jaxDrugInformation.getEntity().substring(0, 1).toUpperCase()
										+ jaxDrugInformation.getEntity().substring(1) : "",
						"System",
						jaxDrugInformation.getGene1() != null ? jaxDrugInformation.getGene1().equals("MSI")
								? "MSIsensor" : jaxDrugInformation.getGene1() : null,
						jaxDrugInformation.getGene2() != null ? jaxDrugInformation.getGene2().equals("MSI")
								? "MSIsensor" : jaxDrugInformation.getGene2() : null,
						true, true, true,
						jaxDrugInformation.getEvidenceText() != null ?

								jaxDrugInformation.getEvidenceText().substring(0, 1).toUpperCase()
										+ jaxDrugInformation.getEvidenceText().substring(1) : "",
						"CKB-JAX" + ((jaxDrugInformation.getUpdateDate() != null
								|| jaxDrugInformation.getCreateDate() != null) ? " ("
								+ ((jaxDrugInformation.getCreateDate() != null) ? "Creation Date: "
								+ jaxDrugInformation.getCreateDate()
								.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "")
								+ ((jaxDrugInformation.getUpdateDate() != null) ? " Update Date: "
								+ jaxDrugInformation.getUpdateDate()
								.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "")
								+ ")" : ""), "", LocalDateTime.now(), null, "System", LocalDateTime.now(), null,
						false
				);
			}
			//references
			if (jaxDrugInformation.getReference() != null && newDrugInformation != null) {
				WDB_Reference ref = new WDB_Reference(
						UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
								WDB_Reference.class.toString() + KnowledgeBaseEnum.JAX
										+ jaxDrugInformation.getReference() + jaxDrugInformation.getAuthors()
										+ jaxDrugInformation.getJournal() + jaxDrugInformation.getUrl()
										+ jaxDrugInformation.getTitle() + jaxDrugInformation.getPublicationdate()
										+ "JAX_DRUG_INFORMATIONS" + KnowledgeBaseEnum.JAX + "PMID"),
						"PMID: " + jaxDrugInformation.getReference(),
						KnowledgeBaseEnum.JAX.toString(),
						KnowledgeBaseEnum.JAX.toString(),
						jaxDrugInformation.getTitle(),
						jaxDrugInformation.getAuthors(),
						jaxDrugInformation.getJournal(),
						jaxDrugInformation.getPublicationdate(),
						"https://pubmed.ncbi.nlm.nih.gov/" + jaxDrugInformation.getReference() + "/",
						jaxDrugInformation.getLevelOfEvidence().replace(" (CKB-JAX)", ""),
						KnowledgeBaseEnum.JAX.toString(), "", WDBStateEnum.EXTERNAL, "System",
						LocalDateTime.now());
				newDrugInformation.getReferences().add(ref);
			} else if (jaxDrugInformation.getUrl() != null && !jaxDrugInformation.getUrl().isEmpty()
					&& newDrugInformation != null) {
				WDB_Reference ref = new WDB_Reference(
						UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
								WDB_Reference.class.toString() + KnowledgeBaseEnum.JAX
										+ jaxDrugInformation.getReference() + jaxDrugInformation.getAuthors()
										+ jaxDrugInformation.getJournal() + jaxDrugInformation.getUrl()
										+ jaxDrugInformation.getTitle() + jaxDrugInformation.getPublicationdate()
										+ "JAX_DRUG_INFORMATIONS" + KnowledgeBaseEnum.JAX + "URL")
						, jaxDrugInformation.getUrl(),
						KnowledgeBaseEnum.JAX.toString(),
						KnowledgeBaseEnum.JAX.toString(),
						jaxDrugInformation.getTitle(), jaxDrugInformation.getAuthors(),
						jaxDrugInformation.getJournal(), jaxDrugInformation.getPublicationdate(),
						jaxDrugInformation.getUrl(),
						null, null, "", WDBStateEnum.EXTERNAL, "System",
						LocalDateTime.now());
				newDrugInformation.getReferences().add(ref);
			}
			if (drug_informations.stream().noneMatch(a -> a.getId().equals(id))) {
				drug_informations.add(newDrugInformation);
			}
		}
		return drug_informations;
	}

	public List<WDB_EffectInformation> getEffectInformations() {
		List<JaxEffectInformation> jax_effects = context.selectFrom(JAX_EFFECT_INFORMATION).where(
				JAX_EFFECT_INFORMATION.EFFECT.isNotNull().and(JAX_EFFECT_INFORMATION.EFFECT.ne("unknown"))
						.and(JAX_EFFECT_INFORMATION.EFFECT.ne("Unknown"))
						.and(JAX_EFFECT_INFORMATION.EFFECT.ne("NA"))).fetchInto(JaxEffectInformation.class);
		List<WDB_EffectInformation> effects = new ArrayList<>();
		for (JaxEffectInformation e : jax_effects) {
			List<WDB_Reference> references = new ArrayList<>();
			List<JaxEffectInformationReference> jax_references = context
					.selectFrom(JAX_EFFECT_INFORMATION_REFERENCE)
					.where(JAX_EFFECT_INFORMATION_REFERENCE.GENE_ID.eq(e.getGeneId())
							.or(JAX_EFFECT_INFORMATION_REFERENCE.VARIANT_ID.eq(e.getVariantId())))
					.fetchInto(JaxEffectInformationReference.class);
			for (JaxEffectInformationReference ref : jax_references) {
				if (ref.getPubMedId() != null) {
					references.add(new WDB_Reference(
							UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
									WDB_Reference.class + "PMID" + "JAX_EFFECT_INFORMATION_REFERENCE"
											+ KnowledgeBaseEnum.JAX + ref.getGeneId() + ref.getTitle() + ref.getUrl()
											+ ref.getAuthors() + ref.getJournal() + ref.getPubMedId() + ref.getDate()
											+ ref.getAbstractText()),
							"PMID: " + ref.getPubMedId(),
							KnowledgeBaseEnum.JAX.toString(),
							KnowledgeBaseEnum.JAX.toString(),
							ref.getTitle(), ref.getAuthors(), ref.getJournal(), ref.getDate(),
							"https://pubmed.ncbi.nlm.nih.gov/" + ref.getPubMedId() + "/",
							null, null, "", WDBStateEnum.EXTERNAL, "System", LocalDateTime.now()
					));
				} else if (ref.getUrl() != null) {
					references.add(new WDB_Reference(
							UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
									WDB_Reference.class + "URL" + "JAX_EFFECT_INFORMATION_REFERENCE"
											+ KnowledgeBaseEnum.JAX + ref.getGeneId() + ref.getTitle() + ref.getUrl()
											+ ref.getAuthors() + ref.getJournal() + ref.getPubMedId() + ref.getDate()
											+ ref.getAbstractText()),
							ref.getUrl(),
							KnowledgeBaseEnum.JAX.toString(),
							KnowledgeBaseEnum.JAX.toString(),
							ref.getTitle(), ref.getAuthors(), ref.getJournal(), ref.getDate(), ref.getUrl(),
							null, null, "", WDBStateEnum.EXTERNAL, "System", LocalDateTime.now()
					));
				}
			}
			String alteration = e.getAlteration().equals("amp") ? "Amplification"
					: e.getAlteration()
							.replace("exon ", "exon")
							.replace(" ins", "Insertion")
							.replace(" del", "Deletion")
							.replace("fusion", "Fusion")
							.replace("LOH", "Loss-of-function")
							.replace("high", "High")
							.replace("low", "Low")
							.replace("mutant", "Mutation")
							.replace("positive", "Positive")
							.replace("negative", "Negative")
							.replace("rearrange", "Rearrangement")
							.replace("unknown", "Unknown")
							.replace("wild-type", "Wild type");
			WDB_EffectInformation info = new WDB_EffectInformation(
					UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
							WDB_EffectInformation.class + e.getGene()
									+ e.getAlteration() + e.getEffect() + e.getType() + "JAX_EFFECT_INFORMATION"
									+ KnowledgeBaseEnum.JAX),
					UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
							WDB_EffectInformation.class + e.getGene()
									+ e.getAlteration() + e.getEffect() + e.getType() + "JAX_EFFECT_INFORMATION"
									+ KnowledgeBaseEnum.JAX),
					null, null, BiomarkerTagHelper.getTagsForAlteration(alteration), null, null,
					BiomarkerDataTypeEnum.MBM, alteration,
					e.getGene().replace("dec exp", "Decreased Expression")
							.replace("over exp", "Overexpression")
							.replace("oncogene", "Oncogene"),
					null, true, true, WDBStateEnum.EXTERNAL, KnowledgeBaseEnum.JAX.toString(),
					new WDB_Effect(e.getType(), e.getEffect().replace("loss of function", "Loss-of-function")
							.replace("gain of function", "Gain-of-function")),
					references, "System",
					"CKB-JAX" + ((e.getUpdateDate() != null || e.getCreateDate() != null) ? " ("
							+ ((e.getCreateDate() != null) ? "Creation Date: " + e.getCreateDate()
							.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "")
							+ ((e.getUpdateDate() != null) ? " Update Date: " + e.getUpdateDate()
							.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) : "")
							+ ")" : ""), "", LocalDateTime.now(), "System", LocalDateTime.now(), null, false);
			effects.add(info);
		}
		return effects;
	}

	public JAXOverview getJAXOverview() {
		NewestExportWithData newest =
				context.selectFrom(Tables.NEWEST_EXPORT_WITH_DATA)
						.fetchOneInto(NewestExportWithData.class);
		if (newest != null) {
			Overview overview = context.selectFrom(
					de.dkfz.esr.worker.masterwdb.jooq.jax.tables.Overview.OVERVIEW).where(
					de.dkfz.esr.worker.masterwdb.jooq.jax.tables.Overview.OVERVIEW.EXPORT_ID.eq(
							newest.getExportId())).fetchOneInto(Overview.class);
			return new JAXOverview(overview.getExportNumberOfGene(),
					overview.getExportNumberOfMolecularProfile(),
					overview.getExportNumberOfVariant(),
					overview.getExportNumberOfTranscript(),
					overview.getExportNumberOfReference(),
					overview.getExportNumberOfClinicalTrial(),
					overview.getExportNumberOfDrugClass(),
					overview.getExportNumberOfDrug(),
					overview.getExportNumberOfIndication(),
					overview.getExportNumberOfTherapy(),
					overview.getExportNumberOfEfficacyEvidence(),
					overview.getExportNumberOfTreatmentApproach(),
					overview.getExportNumberOfGlobalTherapyApprovalStatus(),
					overview.getExportNumberOfClinicalTrialIndication(),
					overview.getExportNumberOfClinicalTrialTherapy(),
					overview.getExportNumberOfDrugDrugClass(),
					overview.getExportNumberOfDrugTherapy(),
					overview.getExportNumberOfGeneFusionPartner(),
					overview.getExportNumberOfMolecularProfileClinicalTrial(),
					overview.getExportNumberOfMolecularProfileVariant(),
					overview.getExportNumberOfReferenceDrug(),
					overview.getExportNumberOfReferenceEfficacyEvidence(),
					overview.getExportNumberOfReferenceGene(),
					overview.getExportNumberOfReferenceTherapy(),
					overview.getExportNumberOfReferenceTreatmentApproach(),
					overview.getExportNumberOfReferenceVariant(),
					overview.getExportNumberOfCategoryVariantMembership(),
					overview.getExportNumberOfClinicalTrialLocation(),
					overview.getExportNumberOfClinicalTrialContact(),
					overview.getExportDate());
		} else {
			return new JAXOverview(0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
					0, 0, 0, 0, 0, 0, 0, 0, 0, 0,
					0, 0, 0, 0, 0, 0, 0, 0, 0, LocalDateTime.now());
		}
	}
}
