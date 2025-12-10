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

import static de.dkfz.esr.worker.masterwdb.jooq.civic.tables.CivicDataView.CIVIC_DATA_VIEW;
import static de.dkfz.esr.worker.masterwdb.jooq.civic.tables.NewestExportWithData.NEWEST_EXPORT_WITH_DATA;
import static de.dkfz.esr.worker.masterwdb.jooq.civic.tables.Overview.OVERVIEW;

import de.dkfz.esr.kc_dto.dump_data_overview.CivicOverview;
import de.dkfz.esr.kc_dto.enums.BiomarkerDataTypeEnum;
import de.dkfz.esr.kc_dto.enums.DrugTypeEnum;
import de.dkfz.esr.kc_dto.enums.GeneSourceEnum;
import de.dkfz.esr.kc_dto.enums.KnowledgeBaseEnum;
import de.dkfz.esr.kc_dto.enums.WDBStateEnum;
import de.dkfz.esr.kc_dto.kdb.GeneId;
import de.dkfz.esr.kc_dto.kdb.WDB_BiomarkerDescription;
import de.dkfz.esr.kc_dto.kdb.WDB_Drug;
import de.dkfz.esr.kc_dto.kdb.WDB_DrugInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_Gene;
import de.dkfz.esr.kc_dto.kdb.WDB_Pathway;
import de.dkfz.esr.kc_dto.kdb.WDB_Reference;
import de.dkfz.esr.kc_dto.kdb.WDB_Transcript;
import de.dkfz.esr.kc_dto.utility.UUIDv5Generator;
import de.dkfz.esr.worker.masterwdb.config.Worker;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import de.dkfz.esr.worker.masterwdb.jooq.civic.tables.pojos.CivicDataView;
import de.dkfz.esr.worker.masterwdb.jooq.civic.tables.pojos.NewestExportWithData;
import de.dkfz.esr.worker.masterwdb.jooq.civic.tables.pojos.Overview;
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
 * This class reads data from the own CIViC database and map it to the WDB schema
 */
public class CivicDatabaseWorker {

	private final DSLContext context;

	public CivicDatabaseWorker() {
		DataSource ds = ServerConfig.get().getCivicDS();
		Worker config = ServerConfig.get().getConfig();
		this.context = DSL
				.using(ds, SQLDialect.valueOf(config.getDatabases().getCivic().getDialect()));
	}

	/**
	 * Read the genes from the Civic Data View and create WDB-Gene DTOs with the genes, their Civic
	 * and Entrez Synonyms and descriptions.
	 *
	 * @return a list of created WDB_Gene DTOs containing all Genes from the own Civic database.
	 */
	public List<WDB_Gene> getGenes() {
		List<WDB_Gene> genes = new ArrayList<>();
		List<CivicDataView> geneInformations = context
				.selectDistinct(CIVIC_DATA_VIEW.GENE_NAME,
						CIVIC_DATA_VIEW.GENE_CIVIC_URL, CIVIC_DATA_VIEW.GENE_ENTREZ_ID,
						CIVIC_DATA_VIEW.GENE_CIVIC_ID, CIVIC_DATA_VIEW.GENE_DESCRIPTION,
						CIVIC_DATA_VIEW.LAST_REVIEW_DATE)
				.from(CIVIC_DATA_VIEW)
				.fetchInto(CivicDataView.class);
		for (CivicDataView cea : geneInformations) {
			List<GeneId> gene_ids = new ArrayList<>();
			if (cea.getGeneCivicId() != null && !cea.getGeneCivicId().isEmpty()) {
				gene_ids.add(new GeneId(cea.getGeneCivicId(), GeneSourceEnum.CIVIC.toString()));
			}
			if (cea.getGeneEntrezId() != null && !cea.getGeneEntrezId().isEmpty()) {
				gene_ids.add(new GeneId(cea.getGeneEntrezId(), GeneSourceEnum.ENTREZ.toString()));
			}
			List<WDB_BiomarkerDescription> gene_descriptions = new ArrayList<>();
			if (cea.getGeneDescription() != null && !cea.getGeneDescription().isEmpty()) {
				List<WDB_Reference> description_references = new ArrayList<>();
				description_references.add(new WDB_Reference(
						UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
								WDB_Reference.class.toString() + KnowledgeBaseEnum.CIVIC
										+ cea.getGeneCivicUrl()), cea.getGeneCivicUrl(), cea.getCitationSource(),
						KnowledgeBaseEnum.CIVIC.toString(), "Link to Civic", "", "", "",
						cea.getGeneCivicUrl(), null, null, "", WDBStateEnum.EXTERNAL, "System",
						LocalDateTime.now()
				));
				UUID description_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
						UUIDv5Generator.NAMESPACE_OID,
						WDB_BiomarkerDescription.class + cea.getGeneDescription() + cea.getGeneName()
								+ "CIVIC_DATA_VIEW" + KnowledgeBaseEnum.CIVIC);
				gene_descriptions.add(
						new WDB_BiomarkerDescription(description_id, description_id, null, null,
								cea.getGeneName(), BiomarkerTagHelper.getTagsForDescriptionType("Gene Description"),
								cea.getGeneDescription(), null, null,
								KnowledgeBaseEnum.CIVIC.toString(), description_references, "System",
								WDBStateEnum.EXTERNAL, BiomarkerDataTypeEnum.MBM, "Gene Description",
								cea.getLastReviewDate() != null ? "CIViC (Last Review Date: "
										+ cea.getLastReviewDate().format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
										+ ")" : "CIViC", "", LocalDateTime.now(), "System", LocalDateTime.now(), null,
								false)
				);
			}
			List<WDB_Transcript> transcripts = new ArrayList<>();
			List<WDB_Pathway> pathways = new ArrayList<>();

			genes.add(
					new WDB_Gene(cea.getGeneName(), gene_ids, gene_descriptions, transcripts, pathways));

		}
		return genes;
	}

	public List<WDB_DrugInformation> getDrugInformations() {
		List<WDB_DrugInformation> drug_informations = new ArrayList<>();

		List<CivicDataView> civicDrugInformations = context
				.selectDistinct(CIVIC_DATA_VIEW.GENE_NAME,
						CIVIC_DATA_VIEW.VARIANT, CIVIC_DATA_VIEW.DRUGS,
						CIVIC_DATA_VIEW.EVIDENCE_LEVEL, CIVIC_DATA_VIEW.CLINICAL_SIGNIFICANCE,
						CIVIC_DATA_VIEW.DRUG_INTERACTION_TYPE, CIVIC_DATA_VIEW.DISEASE,
						CIVIC_DATA_VIEW.EVIDENCE_STATEMENT, CIVIC_DATA_VIEW.CITATION,
						CIVIC_DATA_VIEW.CITATION_ID, CIVIC_DATA_VIEW.CITATION_SOURCE,
						CIVIC_DATA_VIEW.LAST_REVIEW_DATE)
				.from(CIVIC_DATA_VIEW)
				.fetchInto(CivicDataView.class);
		for (CivicDataView cea : civicDrugInformations) {
			UUID id = UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
					WDB_DrugInformation.class + cea.getGeneName()
							+ cea.getVariant() + cea.getDrugs() + cea.getEvidenceLevel()
							+ cea.getClinicalSignificance() + cea.getDrugInteractionType() + cea.getDisease()
							+ cea.getEvidenceStatement() + cea.getCitationId() + cea.getCitationSource()
							+ cea.getCitation() + "CIVIC_DATA_VIEW" + KnowledgeBaseEnum.CIVIC);
			List<WDB_Reference> references = new ArrayList<>();
			if (cea.getCitation() != null) {
				references.add(new WDB_Reference(
						UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
								WDB_Reference.class.toString() + KnowledgeBaseEnum.CIVIC + cea.getCitationId()
										+ cea.getCitationSource() + cea.getCitationSource())
						,
						cea.getCitationSource() + ": " + cea.getCitationId(),
						cea.getCitationSource(),
						KnowledgeBaseEnum.CIVIC.toString(),
						cea.getCitation(), "", "", "",
						cea.getCitationSource().contains("PubMed") ? "https://pubmed.ncbi.nlm.nih.gov/"
								+ cea.getCitationId() + "/"
								: (cea.getCitationSource().contains("ASCO") ?
										"https://meetinglibrary.asco.org/record/"
												+ cea.getCitationId() + "/" : null),
						null, null, "", WDBStateEnum.EXTERNAL, "System",
						LocalDateTime.now()
				));
			}
			String alteration = cea.getVariant()
					.replace("ALTERNATIVE TRANSCRIPT (ATI)", "Alternative Transcript (ATI)")
					.replace("AMPLIFICATION", "Amplification")
					.replace("DELETION POLYMORPHISM", "Deleteion Polymorphism")
					.replace("DELETION", "Deletion").replace("MUTATION", "Mutation")
					.replace("EXON ", "exon").replace("Exon ", "exon").replace("FRAMESHIFT", "Frameshift")
					.replace("EXPRESSION", "Expression").replace("expression", "Expression")
					.replace("TRUNCATION", "Truncation").replace("LOSS-OF-FUNCTION", "Loss-of-function")
					.replace("LOSS", "Loss").replace("loss", "Loss").replace("FRAME SHIFT", "Frameshift")
					.replace("NUCLEAR", "Nuclear").replace("TRANSLOCATION", "Translocation")
					.replace("OVEREXPRESSION", "Overexpression")
					.replace("PROMOTER HYPERMETHYLATION", "Promoter Methylation")
					.replace("PHOSPHORYLATION", "Phosphorylation")
					.replace("REARRANGEMENT", "Rearrangement").replace("HOMOZYGOSITY", "Homozygosity")
					.replace("UNDEREXPRESSION", "Underexpression").replace("high", "High")
					.replace("ALTERATION", "Alteration")
					.replace("COPY-NEUTRAL Loss OF HETEROZYGOSITY", "Copy-neutral Loss of Heterozygosity")
					.replace("CYTOPLASMIC MISLOCALIZATION", "Cytoplasmic Mislocalization")
					.replace("SKIPPING", "Skipping")
					.replace("rearrangement", "Rearrangement").replace("METHYLATION", "Methylation")
					.replace("OVERExpression", "Overexpression")
					.replace("UNDERExpression", "Underexpression")
					.replace("Wildtype", "Wild type").replace("WILDTYPE", "Wild type")
					.replace("WILD TYPE", "Wild type");
			WDB_DrugInformation newDrugInformation = new WDB_DrugInformation(
					id, id, null, null, BiomarkerTagHelper.getTagsForAlteration(alteration),
					cea.getEvidenceLevel(), null, KnowledgeBaseEnum.CIVIC.toString(), null,
					WDBStateEnum.EXTERNAL,
					KnowledgeBaseEnum.CIVIC.toString(), cea.getClinicalSignificance(),
					cea.getDrugInteractionType(),
					new WDB_Drug(DrugTypeEnum.UNKNOWN, cea.getDrugs()), null, references,
					BiomarkerDataTypeEnum.MBM, alteration,
					cea.getDisease(), "System", cea.getGeneName(), null, true, true, true,
					cea.getEvidenceStatement(),
					cea.getLastReviewDate() != null ? "CIViC (Last Review Date: " + cea.getLastReviewDate()
							.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")) + ")" : "CIViC", "",
					LocalDateTime.now(), null, "System", LocalDateTime.now(), null, false);
			newDrugInformation.setReferences(references);
			drug_informations.add(newDrugInformation);
		}
		return drug_informations;
	}

	public CivicOverview getCivicOverview() {
		NewestExportWithData newest =
				context.selectFrom(NEWEST_EXPORT_WITH_DATA)
						.fetchOneInto(NewestExportWithData.class);
		if (newest != null) {
			Overview overview = context.selectFrom(
					OVERVIEW).where(
					OVERVIEW.EXPORT_ID.eq(newest.getExportId())).fetchOneInto(Overview.class);

			return new CivicOverview(overview.getExportNumberOfEvidences(),
					overview.getExportNumberOfGenes(), overview.getExportNumberOfVariants(),
					overview.getExportDate());
		} else {
			return new CivicOverview(0, 0, 0,
					LocalDateTime.now());
		}
	}
}
