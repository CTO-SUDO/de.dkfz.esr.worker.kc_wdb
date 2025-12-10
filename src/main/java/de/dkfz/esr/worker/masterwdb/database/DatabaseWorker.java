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

import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.BiomarkerDescription.BIOMARKER_DESCRIPTION;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.Drug.DRUG;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.DrugInformation.DRUG_INFORMATION;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.Effect.EFFECT;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.EffectInformation.EFFECT_INFORMATION;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.Gene.GENE;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.GeneIds.GENE_IDS;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.ImportantGenes.IMPORTANT_GENES;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.Pathway.PATHWAY;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.PathwayDescription.PATHWAY_DESCRIPTION;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.Reference.REFERENCE;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.ReferenceForBiomarkerDescription.REFERENCE_FOR_BIOMARKER_DESCRIPTION;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.ReferenceForDrugInformation.REFERENCE_FOR_DRUG_INFORMATION;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.ReferenceForEffectInformation.REFERENCE_FOR_EFFECT_INFORMATION;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.SyncState.SYNC_STATE;
import static de.dkfz.esr.worker.masterwdb.jooq.mateo_db.tables.Transcripts.TRANSCRIPTS;

import de.dkfz.esr.kc_dto.kdb.GeneId;
import de.dkfz.esr.kc_dto.kdb.WDB_BiomarkerDescription;
import de.dkfz.esr.kc_dto.kdb.WDB_Drug;
import de.dkfz.esr.kc_dto.kdb.WDB_DrugInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_Effect;
import de.dkfz.esr.kc_dto.kdb.WDB_EffectInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_Gene;
import de.dkfz.esr.kc_dto.kdb.WDB_Pathway;
import de.dkfz.esr.kc_dto.kdb.WDB_PathwayDescription;
import de.dkfz.esr.kc_dto.kdb.WDB_Reference;
import de.dkfz.esr.kc_dto.kdb.WDB_Transcript;
import de.dkfz.esr.transmissionlibrary.exceptions.ESRException;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

public class DatabaseWorker {

	private final DSLContext context;


	public DatabaseWorker() {
		DataSource ds = ServerConfig.get().getOwnDS();
		this.context = DSL
				.using(ds, SQLDialect
						.valueOf(ServerConfig.get().getConfig().getDatabases().getOwnDataBase().getDialect()));
	}

	public boolean checkSynchronizingRunning() {
		return context.select(DSL.count()).from(SYNC_STATE).where(SYNC_STATE.FINISHED_ID.isNull())
				.fetchOne(0, int.class) > 0;
	}

	//////// Save Dumps ////////

	public void saveCustomDump(List<WDB_Gene> genes, List<WDB_Drug> drugs,
			List<WDB_BiomarkerDescription> bio_descs)
			throws ESRException {
		try {
			for (WDB_Gene gene : genes) {
				saveGene(gene);
			}
			for (WDB_Drug drug : drugs) {
				saveDrug(drug);
			}
			for (WDB_BiomarkerDescription bio_desc : bio_descs) {
				saveBiomarkerDescription(bio_desc);
			}
		} catch (Exception e) {
			throw new ESRException(e);
		}
	}

	public void saveOncoKBAPIDump(List<WDB_Gene> genes,
			List<WDB_DrugInformation> drug_informations,
			List<WDB_EffectInformation> effects, List<String> actionable_genes) throws ESRException {
		try {
			for (WDB_Gene gene : genes) {
				saveGene(gene);
			}
			for (WDB_Drug drug : drug_informations.stream().map(WDB_DrugInformation::getDrug).distinct()
					.collect(Collectors.toList())) {
				saveDrug(drug);
			}
			for (WDB_DrugInformation drug_info : drug_informations) {
				saveDrug_Information(drug_info);
			}
			for (WDB_Effect effect : effects.stream().map(WDB_EffectInformation::getEffect)
					.distinct().collect(Collectors.toList())) {
				saveEffect(effect);
			}
			for (WDB_EffectInformation effect_information : effects) {
				saveEffectInformation(effect_information);
			}
			for (String i : actionable_genes) {
				saveImportantGene(i, "Actionable Genes from OncoKB");
			}
		} catch (Exception e) {
			throw new ESRException(e);
		}
	}

	public void saveCivicDump(List<WDB_Gene> genes, List<WDB_DrugInformation> drugs)
			throws ESRException {
		try {
			for (WDB_Gene gene : genes) {
				saveGene(gene);
			}
			for (WDB_Drug drug : drugs.stream().map(WDB_DrugInformation::getDrug).distinct()
					.collect(Collectors.toList())) {
				saveDrug(drug);
			}
			for (WDB_DrugInformation drug_information : drugs) {
				saveDrug_Information(drug_information);
			}
		} catch (Exception e) {
			throw new ESRException(e);
		}
	}

	public void saveEnsemblDump(List<WDB_Gene> genes) throws ESRException {
		try {
			for (WDB_Gene gene : genes) {
				saveGene(gene);
			}
		} catch (Exception e) {
			throw new ESRException(e);
		}
	}

	public void saveReactomeDump(List<WDB_Gene> genes) throws ESRException {
		try {
			for (WDB_Gene gene : genes) {
				saveGene(gene);
			}
		} catch (Exception e) {
			throw new ESRException(e);
		}
	}

	public void saveJaxDump(List<WDB_Gene> genes, List<WDB_DrugInformation> drug_informations,
			List<WDB_EffectInformation> effect_informations) throws ESRException {
		try {
			for (WDB_Gene gene : genes) {
				saveGene(gene);
			}
			for (WDB_Effect effect : effect_informations.stream().map(WDB_EffectInformation::getEffect)
					.distinct().collect(Collectors.toList())) {
				saveEffect(effect);
			}
			for (WDB_Drug drug : drug_informations.stream().map(WDB_DrugInformation::getDrug).distinct()
					.collect(Collectors.toList())) {
				saveDrug(drug);
			}
			for (WDB_DrugInformation drug_info : drug_informations) {
				saveDrug_Information(drug_info);
			}
			for (WDB_EffectInformation effect_info : effect_informations) {
				saveEffectInformation(effect_info);
			}
		} catch (Exception e) {
			throw new ESRException(e);
		}
	}


	//////// Save Data ////////
	public void saveGene(WDB_Gene gene) {
		context.insertInto(GENE).columns(GENE.GENE_)
				.values(gene.getGene()).onConflictDoNothing().execute();
		if (gene.getGene_ids() != null && !gene.getGene_ids().isEmpty()) {
			for (GeneId geneId : gene.getGene_ids()) {
				saveGeneId(gene.getGene(), geneId);
			}
		}
		if (gene.getGene_descriptions() != null && !gene.getGene_descriptions().isEmpty()) {
			for (WDB_BiomarkerDescription biomarkerDescription : gene.getGene_descriptions()) {
				saveBiomarkerDescription(biomarkerDescription);
			}
		}
		if (gene.getTranscripts() != null && !gene.getTranscripts().isEmpty()) {
			for (WDB_Transcript transcripts : gene.getTranscripts()) {
				saveTranscript(transcripts, gene.getGene());
			}
		}
		if (gene.getPathways() != null && !gene.getPathways().isEmpty()) {
			for (WDB_Pathway pathway : gene.getPathways()) {
				savePathway(pathway, gene.getGene());
			}
		}
		if (gene.getTypes() != null && !gene.getTypes().isEmpty()) {
			for (String important : gene.getTypes()) {
				saveImportantGene(gene.getGene(), important);
			}
		}
	}

	private void saveImportantGene(String gene, String type) {
		context.insertInto(IMPORTANT_GENES).columns(IMPORTANT_GENES.GENE, IMPORTANT_GENES.TYPE)
				.values(gene, type).onDuplicateKeyIgnore().execute();
	}

	public void saveDrug(WDB_Drug drug) {
		context.insertInto(DRUG).columns(DRUG.DRUG_, DRUG.TYPE)
				.values(drug.getDrug(), drug.getType().toString())
				.onConflictDoNothing().execute();
	}

	public void saveEffect(WDB_Effect effect) {
		context.insertInto(EFFECT).columns(EFFECT.EFFECT_, EFFECT.TYPE)
				.values(effect.getEffect(), effect.getType())
				.onConflictDoNothing().execute();
	}

	public void saveReference(WDB_Reference reference) {
		context.insertInto(REFERENCE)
				.columns(REFERENCE.ID, REFERENCE.AUTHORS, REFERENCE.JOURNAL,
						REFERENCE.KNOWLEDGEBASE, REFERENCE.PUBLICATION_DATE,
						REFERENCE.REFERENCE_, REFERENCE.SOURCE, REFERENCE.TITLE,
						REFERENCE.URL)
				.values(reference.getId(), reference.getAuthors(), reference.getJournal(),
						reference.getKnowledgebase(), reference.getPublicationdate(),
						reference.getReference(), reference.getSource(), reference.getTitle(),
						reference.getUrl())
				.onDuplicateKeyUpdate()
				.set(REFERENCE.AUTHORS, reference.getAuthors())
				.set(REFERENCE.JOURNAL, reference.getJournal())
				.set(REFERENCE.KNOWLEDGEBASE, reference.getKnowledgebase())
				.set(REFERENCE.PUBLICATION_DATE, reference.getPublicationdate())
				.set(REFERENCE.REFERENCE_, reference.getReference())
				.set(REFERENCE.SOURCE, reference.getSource())
				.set(REFERENCE.TITLE, reference.getTitle())
				.set(REFERENCE.URL, reference.getUrl())
				.set(REFERENCE.TIMESTAMP, LocalDateTime.now())
				.execute();
	}

	public void saveTranscript(WDB_Transcript transcript, String gene) {
		context.insertInto(TRANSCRIPTS)
				.columns(TRANSCRIPTS.TRANSCRIPT, TRANSCRIPTS.VERSION, TRANSCRIPTS.GENE,
						TRANSCRIPTS.BP_LENGTH, TRANSCRIPTS.TSL, TRANSCRIPTS.BIOTYPE,
						TRANSCRIPTS.KNOWLEDGEBASE)
				.values(transcript.getEnsemble_id(), transcript.getTranscript_version(), gene,
						transcript.getBplength(), transcript.getTsl(), transcript.getBiotype(),
						transcript.getKnowledgebase())
				.onDuplicateKeyUpdate()
				.set(TRANSCRIPTS.GENE, gene)
				.set(TRANSCRIPTS.BP_LENGTH, transcript.getBplength())
				.set(TRANSCRIPTS.TSL, transcript.getTsl())
				.set(TRANSCRIPTS.VERSION, transcript.getTranscript_version())
				.set(TRANSCRIPTS.BIOTYPE, transcript.getBiotype())
				.set(TRANSCRIPTS.KNOWLEDGEBASE, transcript.getKnowledgebase())
				.set(TRANSCRIPTS.TIMESTAMP, LocalDateTime.now())
				.execute();
	}

	public void saveGeneId(String gene, GeneId geneId) {
		context.insertInto(GENE_IDS)
				.columns(GENE_IDS.GENE, GENE_IDS.ID, GENE_IDS.TYPE)
				.values(gene, geneId.getGene_id(), geneId.getGene_type())
				.onDuplicateKeyUpdate().set(GENE_IDS.GENE, gene)
				.set(GENE_IDS.TYPE, geneId.getGene_type())
				.set(GENE_IDS.TIMESTAMP, LocalDateTime.now()).execute();
	}

	public void savePathway(WDB_Pathway pathway, String genename) {
		context.insertInto(PATHWAY).columns(
				PATHWAY.PATHWAY_).values(pathway.getPathway()).onDuplicateKeyIgnore().execute();
		for (WDB_PathwayDescription desc : pathway.getDescriptions()) {
			context.insertInto(PATHWAY_DESCRIPTION)
					.columns(
							PATHWAY_DESCRIPTION.ID,
							PATHWAY_DESCRIPTION.ORIGIN_ID,
							PATHWAY_DESCRIPTION.GENE,
							PATHWAY_DESCRIPTION.PATHWAY,
							PATHWAY_DESCRIPTION.KNOWLEDGEBASE,
							PATHWAY_DESCRIPTION.DESCRIPTION,
							PATHWAY_DESCRIPTION.STATE,
							PATHWAY_DESCRIPTION.USER,
							PATHWAY_DESCRIPTION.SOURCE,
							PATHWAY_DESCRIPTION.COMMENT,
							PATHWAY_DESCRIPTION.TIMESTAMP,
							PATHWAY_DESCRIPTION.CREATOR,
							PATHWAY_DESCRIPTION.CREATION_DATE
					)
					.values(desc.getId(), desc.getOrigin_id(), genename, pathway.getPathway(),
							desc.getKnowledgebase(),
							desc.getDescription(),
							desc.getState().toString(), desc.getUser(), desc.getSource(), desc.getComment(),
							LocalDateTime.now(), desc.getCreator(), desc.getCreation_date())
					.onDuplicateKeyUpdate()
					.set(PATHWAY_DESCRIPTION.PATHWAY, pathway.getPathway())
					.set(PATHWAY_DESCRIPTION.DESCRIPTION, desc.getDescription())
					.set(PATHWAY_DESCRIPTION.SOURCE, desc.getSource())
					.set(PATHWAY_DESCRIPTION.STATE, desc.getState().toString())
					.set(PATHWAY_DESCRIPTION.TIMESTAMP, LocalDateTime.now())
					.set(PATHWAY_DESCRIPTION.USER, desc.getUser())
					.execute();
		}
	}

	public void saveBiomarkerDescription(WDB_BiomarkerDescription biomarker_description) {
		context.insertInto(BIOMARKER_DESCRIPTION)
				.columns(BIOMARKER_DESCRIPTION.ID, BIOMARKER_DESCRIPTION.ORIGIN_ID,
						BIOMARKER_DESCRIPTION.TAGS,
						BIOMARKER_DESCRIPTION.DESCRIPTION,
						BIOMARKER_DESCRIPTION.BIOMARKER, BIOMARKER_DESCRIPTION.BIOMARKER_TYPE,
						BIOMARKER_DESCRIPTION.KNOWLEDGEBASE, BIOMARKER_DESCRIPTION.SOURCE,
						BIOMARKER_DESCRIPTION.USER, BIOMARKER_DESCRIPTION.STATE,
						BIOMARKER_DESCRIPTION.BIOMARKER_TYPE, BIOMARKER_DESCRIPTION.TYPE,
						BIOMARKER_DESCRIPTION.EVIDENCE_LEVEL, BIOMARKER_DESCRIPTION.EVIDENCE_LEVEL_SOURCE,
						BIOMARKER_DESCRIPTION.TIMESTAMP,
						BIOMARKER_DESCRIPTION.CREATOR,
						BIOMARKER_DESCRIPTION.CREATION_DATE)
				.values(biomarker_description.getId(), biomarker_description.getId(),
						biomarker_description.getTags() != null ? biomarker_description.getTags()
								.toArray(new String[0]) : null,
						biomarker_description.getDescription(),
						biomarker_description.getBiomarker(),
						biomarker_description.getBiomarker_type(),
						biomarker_description.getKnowledgebase(), biomarker_description.getSource(),
						biomarker_description.getUser(),
						biomarker_description.getState().toString(),
						biomarker_description.getBiomarker_type(),
						biomarker_description.getType(),
						biomarker_description.getLevel_of_evidence(),
						biomarker_description.getLevel_of_evidence_source(),
						LocalDateTime.now(),
						biomarker_description.getCreator(), biomarker_description.getCreation_date())
				.onDuplicateKeyUpdate()
				.set(BIOMARKER_DESCRIPTION.DESCRIPTION, biomarker_description.getDescription())
				.set(BIOMARKER_DESCRIPTION.TAGS,
						biomarker_description.getTags() != null ? biomarker_description.getTags()
								.toArray(new String[0]) : null)
				.set(BIOMARKER_DESCRIPTION.BIOMARKER, biomarker_description.getBiomarker())
				.set(BIOMARKER_DESCRIPTION.BIOMARKER_TYPE,
						biomarker_description.getBiomarker_type())
				.set(BIOMARKER_DESCRIPTION.SOURCE, biomarker_description.getSource())
				.set(BIOMARKER_DESCRIPTION.STATE, biomarker_description.getState().toString())
				.set(BIOMARKER_DESCRIPTION.TYPE, biomarker_description.getType())
				.set(BIOMARKER_DESCRIPTION.EVIDENCE_LEVEL, biomarker_description.getLevel_of_evidence())
				.set(BIOMARKER_DESCRIPTION.EVIDENCE_LEVEL_SOURCE,
						biomarker_description.getLevel_of_evidence_source())
				.set(BIOMARKER_DESCRIPTION.TIMESTAMP, LocalDateTime.now())
				.set(BIOMARKER_DESCRIPTION.USER, biomarker_description.getUser())
				.execute();
		if (biomarker_description.getReferences() != null) {
			for (WDB_Reference ref : biomarker_description.getReferences()) {
				saveReference(ref);
				saveReferenceForGeneDescription(biomarker_description.getId(), ref.getId(),
						ref.getLevel_of_evidence(), ref.getLevel_of_evidence_source(),
						biomarker_description.getUser(),
						biomarker_description.getState() != null ? biomarker_description.getState().toString()
								: "");
			}
		}
	}

	public void saveReferenceForGeneDescription(UUID biomarkerDescriptionId, UUID refId,
			String level_of_evidence, String level_of_evidence_source,
			String user, String state) {
		context
				.insertInto(REFERENCE_FOR_BIOMARKER_DESCRIPTION,
						REFERENCE_FOR_BIOMARKER_DESCRIPTION.BIOMARKER_DESCRIPTION_ID,
						REFERENCE_FOR_BIOMARKER_DESCRIPTION.BIOMARKER_DESCRIPTION_ORIGIN_ID,
						REFERENCE_FOR_BIOMARKER_DESCRIPTION.REFERENCE_ID,
						REFERENCE_FOR_BIOMARKER_DESCRIPTION.EVIDENCE_LEVEL,
						REFERENCE_FOR_BIOMARKER_DESCRIPTION.EVIDENCE_LEVEL_SOURCE,
						REFERENCE_FOR_BIOMARKER_DESCRIPTION.USER,
						REFERENCE_FOR_BIOMARKER_DESCRIPTION.STATE)
				.values(biomarkerDescriptionId, biomarkerDescriptionId, refId, level_of_evidence,
						level_of_evidence_source, user,
						state).onConflictDoNothing()
				.execute();
	}

	public void saveDrug_Information(WDB_DrugInformation drug_information) {
		context.insertInto(DRUG_INFORMATION).
				columns(
						DRUG_INFORMATION.ID,
						DRUG_INFORMATION.ORIGIN_ID,
						DRUG_INFORMATION.BIOMARKER,
						DRUG_INFORMATION.TAGS,
						DRUG_INFORMATION.FUSION,
						DRUG_INFORMATION.BIOMARKER_TYPE,
						DRUG_INFORMATION.ALTERATION,
						DRUG_INFORMATION.ENTITY,
						DRUG_INFORMATION.TARGET_POS_NEG,
						DRUG_INFORMATION.ALTERATION_POS_NEG,
						DRUG_INFORMATION.ENTITY_POS_NEG,
						DRUG_INFORMATION.DRUG,
						DRUG_INFORMATION.DRUG_EXPRESSION,
						DRUG_INFORMATION.EFFECT_OF_DRUG,
						DRUG_INFORMATION.EVIDENCE_LEVEL,
						DRUG_INFORMATION.EVIDENCE_LEVEL_SOURCE,
						DRUG_INFORMATION.PRESCRIPTION_INFORMATION,
						DRUG_INFORMATION.STATE,
						DRUG_INFORMATION.KNOWLEDGEBASE,
						DRUG_INFORMATION.USER,
						DRUG_INFORMATION.EVIDENCE_TEXT,
						DRUG_INFORMATION.SOURCE,
						DRUG_INFORMATION.TIMESTAMP,
						DRUG_INFORMATION.CREATOR,
						DRUG_INFORMATION.CREATION_DATE)
				.values(
						drug_information.getId(),
						drug_information.getId(),
						drug_information.getBiomarker(),
						drug_information.getTags() != null ? drug_information.getTags().toArray(new String[0])
								: null,
						drug_information.getFusion(),
						drug_information.getBiomarker_type(),
						drug_information.getAlteration(),
						drug_information.getEntity(),
						drug_information.getTarget_pos_neg(),
						drug_information.getAlteration_pos_neg(),
						drug_information.getEntity_pos_neg(),
						drug_information.getDrug().getDrug() != null ? drug_information.getDrug().getDrug()
								: "N/A",
						drug_information.getDrug_expression(),
						drug_information.getEffect_of_drug(),
						drug_information.getLevel_of_evidence(),
						drug_information.getLevel_of_evidence_source(),
						drug_information.getPrescription_information(),
						drug_information.getState().toString(),
						drug_information.getKnowledgebase(),
						drug_information.getUser(),
						drug_information.getEvidence_text(),
						drug_information.getSource(),
						LocalDateTime.now(),
						drug_information.getCreator(),
						drug_information.getCreation_date()
				).onDuplicateKeyUpdate()
				.set(DRUG_INFORMATION.BIOMARKER, drug_information.getBiomarker())
				.set(DRUG_INFORMATION.TAGS,
						drug_information.getTags() != null ? drug_information.getTags().toArray(new String[0])
								: null)
				.set(DRUG_INFORMATION.FUSION, drug_information.getFusion())
				.set(DRUG_INFORMATION.BIOMARKER_TYPE, drug_information.getBiomarker_type())
				.set(DRUG_INFORMATION.ALTERATION, drug_information.getAlteration())
				.set(DRUG_INFORMATION.ENTITY, drug_information.getEntity())
				.set(DRUG_INFORMATION.TARGET_POS_NEG, drug_information.getTarget_pos_neg())
				.set(DRUG_INFORMATION.ALTERATION_POS_NEG, drug_information.getAlteration_pos_neg())
				.set(DRUG_INFORMATION.ENTITY_POS_NEG, drug_information.getEntity_pos_neg())
				.set(DRUG_INFORMATION.DRUG,
						drug_information.getDrug().getDrug() != null ? drug_information.getDrug().getDrug()
								: "N/A")
				.set(DRUG_INFORMATION.DRUG_EXPRESSION, drug_information.getDrug_expression())
				.set(DRUG_INFORMATION.EFFECT_OF_DRUG, drug_information.getEffect_of_drug())
				.set(DRUG_INFORMATION.EVIDENCE_LEVEL, drug_information.getLevel_of_evidence())
				.set(DRUG_INFORMATION.EVIDENCE_LEVEL_SOURCE, drug_information.getLevel_of_evidence_source())
				.set(DRUG_INFORMATION.PRESCRIPTION_INFORMATION,
						drug_information.getPrescription_information())
				.set(DRUG_INFORMATION.EVIDENCE_TEXT, drug_information.getEvidence_text())
				.set(DRUG_INFORMATION.SOURCE, drug_information.getSource())
				.set(DRUG_INFORMATION.STATE, drug_information.getState().toString())
				.set(DRUG_INFORMATION.TIMESTAMP, LocalDateTime.now())
				.set(DRUG_INFORMATION.USER, drug_information.getUser())
				.execute();
		if (drug_information.getReferences() != null) {
			for (WDB_Reference ref : drug_information.getReferences()) {
				saveReference(ref);
				saveReferenceForDrugInformation(drug_information.getId(), ref.getId(),
						ref.getLevel_of_evidence(), ref.getLevel_of_evidence_source(),
						drug_information.getUser(),
						drug_information.getState() != null ? drug_information.getState().toString() : "");
			}
		}
	}

	public void saveReferenceForDrugInformation(UUID targetId, UUID refId, String level_of_evidence,
			String level_of_evidence_source,
			String user, String state) {
		context.insertInto(REFERENCE_FOR_DRUG_INFORMATION,
						REFERENCE_FOR_DRUG_INFORMATION.DRUG_INFORMATION_ID,
						REFERENCE_FOR_DRUG_INFORMATION.DRUG_INFORMATION_ORIGIN_ID,
						REFERENCE_FOR_DRUG_INFORMATION.REFERENCE_ID,
						REFERENCE_FOR_DRUG_INFORMATION.EVIDENCE_LEVEL,
						REFERENCE_FOR_DRUG_INFORMATION.EVIDENCE_LEVEL_SOURCE,
						REFERENCE_FOR_DRUG_INFORMATION.USER,
						REFERENCE_FOR_DRUG_INFORMATION.STATE)
				.values(targetId, targetId, refId, level_of_evidence, level_of_evidence_source, user, state)
				.onConflictDoNothing().execute();
	}

	public void saveEffectInformation(WDB_EffectInformation effect) {
		context.insertInto(EFFECT_INFORMATION).
				columns(
						EFFECT_INFORMATION.ID,
						EFFECT_INFORMATION.ORIGIN_ID,
						EFFECT_INFORMATION.BIOMARKER,
						EFFECT_INFORMATION.TAGS,
						EFFECT_INFORMATION.FUSION,
						EFFECT_INFORMATION.BIOMARKER_TYPE,
						EFFECT_INFORMATION.ALTERATION,
						EFFECT_INFORMATION.TARGET_POS_NEG,
						EFFECT_INFORMATION.ALTERATION_POS_NEG,
						EFFECT_INFORMATION.EFFECT,
						EFFECT_INFORMATION.TYPE,
						EFFECT_INFORMATION.EVIDENCE_LEVEL,
						EFFECT_INFORMATION.EVIDENCE_LEVEL_SOURCE,
						EFFECT_INFORMATION.STATE,
						EFFECT_INFORMATION.KNOWLEDGEBASE,
						EFFECT_INFORMATION.SOURCE,
						EFFECT_INFORMATION.USER,
						EFFECT_INFORMATION.TIMESTAMP,
						EFFECT_INFORMATION.CREATOR,
						EFFECT_INFORMATION.CREATION_DATE)
				.values(
						effect.getId(),
						effect.getId(),
						effect.getBiomarker(),
						effect.getTags() != null ? effect.getTags().toArray(new String[0]) : null,
						effect.getFusion(),
						effect.getBiomarker_type(),
						effect.getAlteration(),
						effect.getTarget_pos_neg(),
						effect.getAlteration_pos_neg(),
						effect.getEffect().getEffect() != null ? effect.getEffect().getEffect()
								: null,
						effect.getEffect().getType() != null ? effect.getEffect().getType()
								: null,
						effect.getLevel_of_evidence(),
						effect.getLevel_of_evidence_source(),
						effect.getState().toString(),
						effect.getKnowledgebase(),
						effect.getSource(),
						effect.getUser(),
						LocalDateTime.now(),
						effect.getCreator(),
						effect.getCreation_date()
				).onDuplicateKeyUpdate()
				.set(EFFECT_INFORMATION.BIOMARKER, effect.getBiomarker())
				.set(EFFECT_INFORMATION.TAGS,
						effect.getTags() != null ? effect.getTags().toArray(new String[0]) : null)
				.set(EFFECT_INFORMATION.FUSION, effect.getFusion())
				.set(EFFECT_INFORMATION.BIOMARKER_TYPE, effect.getBiomarker_type())
				.set(EFFECT_INFORMATION.ALTERATION, effect.getAlteration())
				.set(EFFECT_INFORMATION.TARGET_POS_NEG, effect.getTarget_pos_neg())
				.set(EFFECT_INFORMATION.ALTERATION_POS_NEG, effect.getAlteration_pos_neg())
				.set(EFFECT_INFORMATION.EVIDENCE_LEVEL, effect.getLevel_of_evidence())
				.set(EFFECT_INFORMATION.EVIDENCE_LEVEL_SOURCE, effect.getLevel_of_evidence_source())
				.set(EFFECT_INFORMATION.EFFECT,
						effect.getEffect().getEffect() != null ? effect.getEffect().getEffect()
								: null)
				.set(EFFECT_INFORMATION.TYPE,
						effect.getEffect().getType() != null ? effect.getEffect().getType()
								: null)
				.set(EFFECT_INFORMATION.SOURCE, effect.getSource())
				.set(EFFECT_INFORMATION.STATE, effect.getState().toString())
				.set(EFFECT_INFORMATION.TIMESTAMP, LocalDateTime.now())
				.set(EFFECT_INFORMATION.USER, effect.getUser())
				.execute();
		if (effect.getReferences() != null) {
			for (WDB_Reference ref : effect.getReferences()) {
				saveReference(ref);
				saveReferenceForEffect(effect.getId(), ref.getId(), ref.getLevel_of_evidence(),
						ref.getLevel_of_evidence_source(), effect.getUser(),
						effect.getState() != null ? effect.getState().toString() : "");
			}
		}
	}

	public void saveReferenceForEffect(UUID targetId, UUID refId, String level_of_evidence,
			String level_of_evidence_source, String user,
			String state) {
		context.insertInto(
						REFERENCE_FOR_EFFECT_INFORMATION,
						REFERENCE_FOR_EFFECT_INFORMATION.EFFECT_INFORMATION_ID,
						REFERENCE_FOR_EFFECT_INFORMATION.EFFECT_INFORMATION_ORIGIN_ID,
						REFERENCE_FOR_EFFECT_INFORMATION.REFERENCE_ID,
						REFERENCE_FOR_EFFECT_INFORMATION.EVIDENCE_LEVEL,
						REFERENCE_FOR_EFFECT_INFORMATION.EVIDENCE_LEVEL_SOURCE,
						REFERENCE_FOR_EFFECT_INFORMATION.USER,
						REFERENCE_FOR_EFFECT_INFORMATION.STATE)
				.values(targetId, targetId, refId, level_of_evidence, level_of_evidence_source, user, state)
				.onConflictDoNothing().execute();
	}

}
