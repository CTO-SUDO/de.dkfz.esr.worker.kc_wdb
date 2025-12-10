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

import static de.dkfz.esr.worker.masterwdb.jooq.ensembl.Tables.NEWEST_EXPORT_WITH_DATA;
import static de.dkfz.esr.worker.masterwdb.jooq.ensembl.tables.EnsemblGene.ENSEMBL_GENE;
import static de.dkfz.esr.worker.masterwdb.jooq.ensembl.tables.EnsemblTranscript.ENSEMBL_TRANSCRIPT;
import static de.dkfz.esr.worker.masterwdb.jooq.ensembl.tables.Overview.OVERVIEW;

import de.dkfz.esr.kc_dto.dump_data_overview.EnsemblOverview;
import de.dkfz.esr.kc_dto.enums.BiomarkerDataTypeEnum;
import de.dkfz.esr.kc_dto.enums.GeneSourceEnum;
import de.dkfz.esr.kc_dto.enums.KnowledgeBaseEnum;
import de.dkfz.esr.kc_dto.enums.WDBStateEnum;
import de.dkfz.esr.kc_dto.kdb.GeneId;
import de.dkfz.esr.kc_dto.kdb.WDB_BiomarkerDescription;
import de.dkfz.esr.kc_dto.kdb.WDB_Gene;
import de.dkfz.esr.kc_dto.kdb.WDB_Transcript;
import de.dkfz.esr.kc_dto.utility.UUIDv5Generator;
import de.dkfz.esr.worker.masterwdb.config.Worker;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import de.dkfz.esr.worker.masterwdb.jooq.ensembl.tables.pojos.EnsemblTranscript;
import de.dkfz.esr.worker.masterwdb.jooq.ensembl.tables.pojos.NewestExportWithData;
import de.dkfz.esr.worker.masterwdb.jooq.ensembl.tables.pojos.Overview;
import de.dkfz.esr.worker.masterwdb.utility.BiomarkerTagHelper;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import org.apache.tomcat.jdbc.pool.DataSource;
import org.jooq.DSLContext;
import org.jooq.SQLDialect;
import org.jooq.impl.DSL;

/**
 * Created on 03.12.2019.
 */
public class EnsemblDatabaseWorker {

	private final DSLContext context;

	public EnsemblDatabaseWorker() {
		DataSource ds = ServerConfig.get().getEnsemblDS();
		Worker config = ServerConfig.get().getConfig();
		this.context = DSL
				.using(ds, SQLDialect.valueOf(config.getDatabases().getEnsembl().getDialect()));
	}

	public List<WDB_Gene> getGenes() {
		List<WDB_Gene> genes = new ArrayList<>();
		List<String> ensembleGenes = context.selectDistinct(ENSEMBL_GENE.GENE_NAME).from(ENSEMBL_GENE)
				.fetch().getValues(ENSEMBL_GENE.GENE_NAME);
		for (String g : ensembleGenes) {
			List<WDB_Transcript> transcripts = new ArrayList<>();
			List<GeneId> geneIds = new ArrayList<>();
			List<WDB_BiomarkerDescription> descriptions = new ArrayList<>();
			List<String> ensembleIds = context.selectDistinct(ENSEMBL_GENE.ENSEMBL_ID).from(ENSEMBL_GENE)
					.where(ENSEMBL_GENE.GENE_NAME.eq(g))
					.fetch().getValues(ENSEMBL_GENE.ENSEMBL_ID);
			for (String id : ensembleIds) {
				geneIds.add(new GeneId(id, GeneSourceEnum.ENSEMBLE.toString()));
				List<EnsemblTranscript> ensembleTranscripts =
						context.selectDistinct(ENSEMBL_TRANSCRIPT.BP_LENGTH,
										ENSEMBL_TRANSCRIPT.TRANSCRIPT_SUPPORT_LEVEL,
										ENSEMBL_TRANSCRIPT.TRANSCRIPT_ID, ENSEMBL_TRANSCRIPT.TRANSCRIPT_VERSION,
										ENSEMBL_TRANSCRIPT.BIOTYPE)
								.from(ENSEMBL_TRANSCRIPT).where(ENSEMBL_TRANSCRIPT.ENSEMBL_ID.eq(id))
								.fetchInto(
										EnsemblTranscript.class);
				for (EnsemblTranscript t : ensembleTranscripts) {
					transcripts.add(
							new WDB_Transcript(t.getTranscriptSupportLevel(), t.getBpLength(),
									t.getTranscriptId(), t.getTranscriptVersion(),
									KnowledgeBaseEnum.ENSEMBL.toString(), t.getBiotype()));
					descriptions.add(new WDB_BiomarkerDescription(
							UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
									(WDB_BiomarkerDescription.class + t.getTranscriptId()
											+ t.getTranscriptSupportLevel() + t.getBpLength()
											+ "Transcript" + KnowledgeBaseEnum.ENSEMBL)),
							UUIDv5Generator.nameUUIDFromNamespaceAndString(UUIDv5Generator.NAMESPACE_OID,
									(WDB_BiomarkerDescription.class + t.getTranscriptId()
											+ t.getTranscriptSupportLevel() + t.getBpLength()
											+ "Transcript" + KnowledgeBaseEnum.ENSEMBL)), null, null, g,
							BiomarkerTagHelper.getTagsForDescriptionType("Transcript"),
							t.getTranscriptId() + "." + t.getTranscriptVersion()
									+ (t.getTranscriptSupportLevel() != null ? " (TSL: "
									+ t.getTranscriptSupportLevel() + ")" : "")
									+ (t.getBpLength() != null ? " (BP Length: " + t.getBpLength() + ")" : "")
									+ (t.getBiotype() != null ? " (Biotype: " + t.getBiotype() + ")" : ""),
							null, null,
							KnowledgeBaseEnum.ENSEMBL.toString(), new ArrayList<>(), "System",
							WDBStateEnum.EXTERNAL, BiomarkerDataTypeEnum.MBM,
							"Transcript", "Ensembl", "", LocalDateTime.now(), "System", LocalDateTime.now(), null,
							false
					));
				}
			}
			genes.add(new WDB_Gene(g, geneIds, descriptions, transcripts, new ArrayList<>()));
		}
		return genes;
	}

	public EnsemblOverview getEnsemblOverview() {
		NewestExportWithData newest =
				context.selectFrom(NEWEST_EXPORT_WITH_DATA)
						.fetchOneInto(NewestExportWithData.class);
		if (newest != null) {

			Overview overview = context.selectFrom(OVERVIEW)
					.where(OVERVIEW.EXPORT_ID.eq(newest.getExportId())).fetchOneInto(Overview.class);

			return new EnsemblOverview(overview.getExportNumberOfGenes(),
					overview.getExportNumberOfTranscripts(), overview.getExportNumberOfAllEntries(),
					overview.getExportDate());
		} else {
			return new EnsemblOverview(0, 0, 0, LocalDateTime.now());
		}
	}
}
