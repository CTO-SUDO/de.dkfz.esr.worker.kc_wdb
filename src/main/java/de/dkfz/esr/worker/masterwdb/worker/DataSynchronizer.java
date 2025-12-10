package de.dkfz.esr.worker.masterwdb.worker;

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


import de.dkfz.esr.kc_dto.kdb.WDB_BiomarkerDescription;
import de.dkfz.esr.kc_dto.kdb.WDB_Drug;
import de.dkfz.esr.kc_dto.kdb.WDB_DrugInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_EffectInformation;
import de.dkfz.esr.kc_dto.kdb.WDB_Gene;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import de.dkfz.esr.worker.masterwdb.database.CivicDatabaseWorker;
import de.dkfz.esr.worker.masterwdb.database.CustomDatabaseWorker;
import de.dkfz.esr.worker.masterwdb.database.DatabaseWorker;
import de.dkfz.esr.worker.masterwdb.database.EnsemblDatabaseWorker;
import de.dkfz.esr.worker.masterwdb.database.JAXDatabaseWorker;
import de.dkfz.esr.worker.masterwdb.database.OncoKBAPIDatabaseService;
import de.dkfz.esr.worker.masterwdb.database.ReactomeDatabaseWorker;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

public class DataSynchronizer {

  private final DatabaseWorker databaseWorker = new DatabaseWorker();
  private final LoggerService loggerService = new LoggerService();

  public void synchronizeAll() {
    String date = LocalDateTime.now().toString();
    try {
      if (!checkSynchronizingRunning()) {
        loggerService.saveLog("Synchronizing all data started (" + date + ")", "");
        List<String> sources = ServerConfig.get().getConfig().getBase().getUsed_sources();
        if (sources.stream().anyMatch(a -> a.equalsIgnoreCase("ensembl"))) {
          synchronizeEnsembl();
        }
        if (sources.stream().anyMatch(a -> a.equalsIgnoreCase("civic"))) {
          synchronizeCivic();
        }
        if (sources.stream().anyMatch(a -> a.equalsIgnoreCase("reactome"))) {
          synchronizeReactome();
        }
        if (sources.stream().anyMatch(a -> a.equalsIgnoreCase("jax-ckb"))) {
          synchronizeJAX();
        }
        if (sources.stream().anyMatch(a -> a.equalsIgnoreCase("oncokb"))) {
          synchronizeOncoKBAPI();
        }
        synchronizeCustom();
        loggerService.saveLog("Synchronizing all data finished (" + date + ")", "");
      }
    } catch (Exception e) {
			loggerService.saveLog("Error synchronizing all data",
					(e.getCause() != null ? e.getCause().toString() : "") + " {Stack Trace: "
							+ Arrays.toString(e.getStackTrace()) + "}");
      loggerService.saveLog("Synchronizing all data finished (" + date + ") with errors", "");
    }
  }

  public boolean checkSynchronizingRunning() {
    DatabaseWorker dbworker = new DatabaseWorker();
    return dbworker.checkSynchronizingRunning();
  }

  public void synchronizeCivic() {
    loggerService.saveLog("Start synchronizing CIViC.", "");
      CivicDatabaseWorker cdb = new CivicDatabaseWorker();
      List<WDB_Gene> genes = cdb.getGenes();
      List<WDB_DrugInformation> drugs = cdb.getDrugInformations();
      if (genes == null || genes.isEmpty() || drugs == null || drugs.isEmpty()) {
        loggerService.saveLog("No data received from CIViC!", "");
      } else {
        try {
          databaseWorker.saveCivicDump(genes, drugs);
        } catch (Exception e) {
          loggerService.saveLog("Error occured synchronizing CIViC Data!",
              e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace())
                  + "}");
        }
      }
    loggerService.saveLog("Finished synchronizing CIViC.", "");
  }

  public void synchronizeOncoKBAPI() {
    loggerService.saveLog("Start synchronizing OncoKB.", "");
    try {
      OncoKBAPIDatabaseService oncoKBAPIDatabaseService = new OncoKBAPIDatabaseService();
      oncoKBAPIDatabaseService.getOncoKBDataFromDB();
      List<WDB_Gene> genes = oncoKBAPIDatabaseService.getGenes();
      List<WDB_DrugInformation> drugs = oncoKBAPIDatabaseService.getDrugs();
      List<WDB_EffectInformation> effects = oncoKBAPIDatabaseService.getEffects();
      List<String> actionable_genes = oncoKBAPIDatabaseService.getActionableGenesFromOncoKB();
      if (genes == null || genes.isEmpty() || drugs == null || drugs.isEmpty()
          || effects == null
          || effects.isEmpty()) {
        loggerService.saveLog("No data received from OncoKB!", "");
      } else {
        databaseWorker.saveOncoKBAPIDump(genes, drugs, effects, actionable_genes);
      }
    } catch (Exception e) {
      loggerService.saveLog("Error occured synchronizing OncoKB Data!",
          e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace()) + "}");
        }
    loggerService.saveLog("Finished synchronizing OncoKB.", "");
  }

  public void synchronizeEnsembl() {
    loggerService.saveLog("Start synchronizing Ensembl.", "");
      EnsemblDatabaseWorker ensemblDatabaseWorker = new EnsemblDatabaseWorker();
      List<WDB_Gene> dump = ensemblDatabaseWorker.getGenes();
      if (dump == null || dump.isEmpty()) {
        loggerService.saveLog("No data received from Ensembl!", "");
      } else {
        try {
          databaseWorker.saveEnsemblDump(dump);
        } catch (Exception e) {
          loggerService.saveLog("Error occured synchronizing Ensembl Data!",
              e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace())
                  + "}");
        }
      }
    loggerService.saveLog("Finished synchronizing Ensembl.", "");
  }

  public void synchronizeReactome() {
    loggerService.saveLog("Start synchronizing Reactome.", "");
      ReactomeDatabaseWorker reactomeDatabaseWorker = new ReactomeDatabaseWorker();
      List<WDB_Gene> dump = reactomeDatabaseWorker.getGenes();
    if (dump == null || dump.isEmpty()) {
        loggerService.saveLog("No data received from Reactome!", "");
      } else {
        try {
          databaseWorker.saveReactomeDump(dump);
        } catch (Exception e) {
          loggerService.saveLog("Error occured synchronizing Reactome Data!",
              e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace())
                  + "}");
        }
      }
    loggerService.saveLog("Finished synchronizing Reactome.", "");
  }

  public void synchronizeJAX() {
    loggerService.saveLog("Start synchronizing JAX.", "");
      JAXDatabaseWorker jaxDatabaseWorker = new JAXDatabaseWorker();
      List<WDB_Gene> dump_genes = jaxDatabaseWorker.getGenes();
      List<WDB_DrugInformation> dump_drug_informations = jaxDatabaseWorker.getDrugInformations();
      List<WDB_EffectInformation> dump_effect_informations = jaxDatabaseWorker.getEffectInformations();
    if (dump_genes == null || dump_genes.isEmpty() || dump_drug_informations == null
        || dump_drug_informations.isEmpty() || dump_effect_informations == null
        || dump_effect_informations.isEmpty()) {
        loggerService.saveLog("No data received from CKB-JAX!", "");
      } else {
        try {
          databaseWorker.saveJaxDump(dump_genes, dump_drug_informations, dump_effect_informations);
        } catch (Exception e) {
          loggerService.saveLog("Error occured synchronizing CKB-JAX Data!",
              e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace())
                  + "}");
        }
      }
    loggerService.saveLog("Finished synchronizing CKB-JAX.", "");
  }

  public void synchronizeCustom() {
    loggerService.saveLog("Start synchronizing custom.", "");
      CustomDatabaseWorker customDatabaseWorker = new CustomDatabaseWorker();
      List<WDB_Gene> dump_genes = customDatabaseWorker.getGenes();
      List<WDB_Drug> dump_drugs = customDatabaseWorker.getDrugs();
      List<WDB_BiomarkerDescription> bio_descs = customDatabaseWorker.getBiomarkerDescription();
      if (dump_genes == null || dump_genes.isEmpty() || dump_drugs == null
          || dump_drugs.isEmpty() || bio_descs == null
          || bio_descs.isEmpty()) {
        loggerService.saveLog("No data received from custom!", "");
      } else {
        try {
          databaseWorker.saveCustomDump(dump_genes, dump_drugs, bio_descs);
        } catch (Exception e) {
          loggerService.saveLog("Error occured synchronizing custom Data!",
              e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace())
                  + "}");
        }
      }
    loggerService.saveLog("Finished synchronizing custom.", "");
  }
}
