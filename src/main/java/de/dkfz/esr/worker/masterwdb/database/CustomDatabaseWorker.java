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

import static de.dkfz.esr.worker.masterwdb.jooq.custom.tables.Drug.DRUG;
import static de.dkfz.esr.worker.masterwdb.jooq.custom.tables.Drugclass.DRUGCLASS;
import static de.dkfz.esr.worker.masterwdb.jooq.custom.tables.GeneList.GENE_LIST;
import static de.dkfz.esr.worker.masterwdb.jooq.custom.tables.ImportantGenes.IMPORTANT_GENES;
import static de.dkfz.esr.worker.masterwdb.jooq.custom.tables.OwnBiomarkerDescriptions.OWN_BIOMARKER_DESCRIPTIONS;

import de.dkfz.esr.kc_dto.enums.BiomarkerDataTypeEnum;
import de.dkfz.esr.kc_dto.enums.DrugTypeEnum;
import de.dkfz.esr.kc_dto.enums.GeneSourceEnum;
import de.dkfz.esr.kc_dto.enums.WDBStateEnum;
import de.dkfz.esr.kc_dto.kdb.GeneId;
import de.dkfz.esr.kc_dto.kdb.WDB_BiomarkerDescription;
import de.dkfz.esr.kc_dto.kdb.WDB_Drug;
import de.dkfz.esr.kc_dto.kdb.WDB_Gene;
import de.dkfz.esr.kc_dto.kdb.WDB_Reference;
import de.dkfz.esr.kc_dto.utility.UUIDv5Generator;
import de.dkfz.esr.worker.masterwdb.config.Worker;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import de.dkfz.esr.worker.masterwdb.jooq.custom.tables.pojos.Drug;
import de.dkfz.esr.worker.masterwdb.jooq.custom.tables.pojos.Drugclass;
import de.dkfz.esr.worker.masterwdb.jooq.custom.tables.pojos.GeneList;
import de.dkfz.esr.worker.masterwdb.jooq.custom.tables.pojos.ImportantGenes;
import de.dkfz.esr.worker.masterwdb.jooq.custom.tables.pojos.OwnBiomarkerDescriptions;
import de.dkfz.esr.worker.masterwdb.utility.BiomarkerTagHelper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

public class CustomDatabaseWorker {

	private final DSLContext context;

	public CustomDatabaseWorker() {
		DataSource ds = ServerConfig.get().getCustomDS();
		Worker config = ServerConfig.get().getConfig();
		this.context = DSL
				.using(ds, SQLDialect.valueOf(config.getDatabases().getCustom().getDialect()));
	}

	public List<WDB_Drug> getDrugs() {
		List<WDB_Drug> drugs = new ArrayList<>();
		List<Drug> drugsFromDB = context.selectFrom(DRUG).fetchInto(Drug.class);
		List<Drugclass> drugClassesFromDB = context.selectFrom(DRUGCLASS).fetchInto(Drugclass.class);
		for (Drug drug : drugsFromDB) {
			drugs.add(new WDB_Drug(DrugTypeEnum.DRUG, drug.getDrug()));
		}
		for (Drugclass drug : drugClassesFromDB) {
			drugs.add(new WDB_Drug(DrugTypeEnum.DRUG_CLASS, drug.getDrugClass()));
		}
		return drugs;
	}

	public List<WDB_Gene> getGenes() {
		List<WDB_Gene> genes = new ArrayList<>();
		List<GeneList> genelist = context.selectFrom(GENE_LIST).fetchInto(GeneList.class);
		for (GeneList gene : genelist) {
			List<GeneId> geneIds = new ArrayList<>();
			if (gene.getEntrezId() != null) {
				geneIds.add(new GeneId(gene.getEntrezId(), GeneSourceEnum.ENTREZ.toString()));
			}
			List<WDB_BiomarkerDescription> descriptions = new ArrayList<>();
			if (gene.getGeneName() != null) {
				geneIds.add(new GeneId(gene.getGeneName(), GeneSourceEnum.FULL_NAME.toString()));
				UUID description_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
						UUIDv5Generator.NAMESPACE_OID,
						(WDB_BiomarkerDescription.class + gene.getGeneName() + "GENE_LIST" + "Gene name"
								+ "Custom"));
				descriptions.add(
						new WDB_BiomarkerDescription(description_id, description_id, null, null,
								gene.getHugoSymbol(), BiomarkerTagHelper.getTagsForDescriptionType("Gene Name"),
								gene.getGeneName(),
								"", "", "MASTER", new ArrayList<>(), "System", WDBStateEnum.ACCEPTED,
								BiomarkerDataTypeEnum.MBM, "Gene Name", "MASTER", "",
								LocalDateTime.now(), "System", LocalDateTime.now(), null, false));
			}
			if (gene.getHgncSymbols() != null) {
				UUID description_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
						UUIDv5Generator.NAMESPACE_OID,
						(WDB_BiomarkerDescription.class + gene.getHgncSymbols() + "GENE_LIST" + "HGNC Symbols"
								+ "Custom"));
				descriptions.add(
						new WDB_BiomarkerDescription(description_id, description_id, null, null,
								gene.getHugoSymbol(), BiomarkerTagHelper.getTagsForDescriptionType("HGNC Symbols"),
								gene.getHgncSymbols(),
								"", "", "MASTER", new ArrayList<>(), "System", WDBStateEnum.ACCEPTED,
								BiomarkerDataTypeEnum.MBM, "HGNC Symbols", "MASTER", "",
								LocalDateTime.now(), "System", LocalDateTime.now(), null, false));
			}
			if (gene.getCancerConsensusGene() != null) {
				UUID description_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
						UUIDv5Generator.NAMESPACE_OID,
						(WDB_BiomarkerDescription.class + gene.getCancerConsensusGene() + "GENE_LIST"
								+ "Cancer Consensus Gene" + "Custom"));
				descriptions.add(
						new WDB_BiomarkerDescription(description_id, description_id, null, null,
								gene.getHugoSymbol(),
								BiomarkerTagHelper.getTagsForDescriptionType("Cancer Gene Consensus"),
								gene.getCancerConsensusGene(),
								"", "", "MASTER", new ArrayList<>(), "System", WDBStateEnum.ACCEPTED,
								BiomarkerDataTypeEnum.MBM, "Cancer Gene Consensus", "MASTER", "",
								LocalDateTime.now(), "System", LocalDateTime.now(), null, false));
			}
			genes.add(new WDB_Gene(gene.getHugoSymbol(), geneIds, descriptions, new ArrayList<>(),
					new ArrayList<>()));
		}

		List<ImportantGenes> importantGenelist = context.selectFrom(IMPORTANT_GENES)
				.fetchInto(ImportantGenes.class);
		for (ImportantGenes ig : importantGenelist) {
			WDB_Gene ig_gene = new WDB_Gene(ig.getGene());
			if (ig.getDruggable()) {
				ig_gene.getTypes().add("Genes from Druggable Lesions");
			}
			if (ig.getGoiexpression()) {
				ig_gene.getTypes().add("GOIs for Expressions");
			}
			if (ig.getCancerGeneCensus()) {
				ig_gene.getTypes().add("Cancer Gene Census from COSMIC");
			}
			if (ig.getGoi()) {
				ig_gene.getTypes().add("GOIs");
			}
			genes.add(ig_gene);
		}
		return genes;
	}

	public List<WDB_BiomarkerDescription> getBiomarkerDescription() {
		List<WDB_BiomarkerDescription> biomarker_descriptions = new ArrayList<>();
		List<OwnBiomarkerDescriptions> own_descriptions = context.selectFrom(
				OWN_BIOMARKER_DESCRIPTIONS).fetchInto(OwnBiomarkerDescriptions.class);
		for (OwnBiomarkerDescriptions own : own_descriptions) {
			UUID description_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
					UUIDv5Generator.NAMESPACE_OID,
					WDB_BiomarkerDescription.class + "IBM Description" + own.getName() + own.getCategory()
							+ "Custom");
			List<WDB_Reference> references = new ArrayList<>();
			if (own.getReference() != null && !own.getReference().isEmpty()) {
				String[] referencesSplitted = own.getReference().split(" , ");
				for (String s : referencesSplitted) {
					UUID ref_id = UUIDv5Generator.nameUUIDFromNamespaceAndString(
							UUIDv5Generator.NAMESPACE_OID,
							WDB_BiomarkerDescription.class + "IBM Custom Reference" + own.getName()
									+ own.getCategory() + s + "Custom");
					references.add(
							new WDB_Reference(ref_id, s.contains("cancer.sanger.ac.uk") ? "COSMIC Link" : s,
									"COSMIC", "MASTER", "", "", "", "",
									s.contains("https://") ? s : "", null, null, null, WDBStateEnum.ACCEPTED,
									"System",
									LocalDateTime.now()));
				}
			}
			biomarker_descriptions.add(
					new WDB_BiomarkerDescription(description_id, description_id, null, null,
							own.getCategory(),
							BiomarkerTagHelper.getTagsForDescriptionType(own.getCategory() + " Description"),
							own.getDescription(),
							null, null, "MASTER", references, "System", WDBStateEnum.ACCEPTED,
							BiomarkerDataTypeEnum.IBM, own.getCategory() + " Description", "MASTER", "",
							LocalDateTime.now(), "System", LocalDateTime.now(), null, false));
		}
		return biomarker_descriptions;
	}
}
