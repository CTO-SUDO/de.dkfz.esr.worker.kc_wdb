package de.dkfz.esr.worker.masterwdb.rest;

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


import de.dkfz.esr.kc_dto.dump_data_overview.CivicOverview;
import de.dkfz.esr.kc_dto.dump_data_overview.EnsemblOverview;
import de.dkfz.esr.kc_dto.dump_data_overview.JAXOverview;
import de.dkfz.esr.kc_dto.dump_data_overview.OncoKBOverview;
import de.dkfz.esr.kc_dto.dump_data_overview.ReactomOverview;
import de.dkfz.esr.kc_dto.enums.KnowledgeBaseEnum;
import de.dkfz.esr.kc_dto.kc_pool.DumpOverview;
import de.dkfz.esr.kc_dto.kc_pool.DumpOverviewList;
import de.dkfz.esr.worker.masterwdb.database.CivicDatabaseWorker;
import de.dkfz.esr.worker.masterwdb.database.EnsemblDatabaseWorker;
import de.dkfz.esr.worker.masterwdb.database.JAXDatabaseWorker;
import de.dkfz.esr.worker.masterwdb.database.OncoKBAPIDatabaseService;
import de.dkfz.esr.worker.masterwdb.database.ReactomeDatabaseWorker;
import de.dkfz.esr.worker.masterwdb.worker.DataSynchronizer;
import de.dkfz.esr.worker.masterwdb.worker.LoggerService;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import javax.ws.rs.GET;
import javax.ws.rs.Path;
import javax.ws.rs.Produces;
import javax.ws.rs.core.Context;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.UriInfo;

/**
 * Rest interface of the app. Every request starts with "URL/api/" .
 */
@Path(MainRestService.webContextPath)
public class MainRestService {

	static final String webContextPath = "/api";
	@Context
	UriInfo uriInfo;


	/**
	 * This method return a JSON object with just the version number of the inherenting worker.
	 *
	 * @return Map which is normally interpreted as simple JSON.
	 */
	@Path("/version")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String, String> versionJSON() {
		return getVersionJson();
	}

	public Map<String, String> getVersionJson() {
		Map<String, String> versionMap = new HashMap<>();
		versionMap.put("KC_WDB_WORKER_Version", getKCWorkerVersion());
		versionMap.put("KC_DTO_Version", getDTOVersion());
		versionMap.put("Transmission_Library_Version", getTransmissionLibraryVersion());
		return versionMap;
	}

	public String getKCWorkerVersion() {
		try {
			Properties properties = new Properties();
			properties.load(this.getClass().getClassLoader().getResourceAsStream("kc.properties"));
			return properties.getProperty("project.version");
		} catch (Exception e) {
			return "";
		}
	}

	public String getDTOVersion() {
		try {
			Properties properties = new Properties();
			properties.load(this.getClass().getClassLoader().getResourceAsStream("kc.properties"));
			return properties.getProperty("kc_dto.version");
		} catch (Exception e) {
			return "";
		}
	}

	public String getTransmissionLibraryVersion() {
		try {
			Properties properties = new Properties();
			properties.load(this.getClass().getClassLoader().getResourceAsStream("kc.properties"));
			return properties.getProperty("transmissionlibrary.version");
		} catch (Exception e) {
			return "";
		}
	}

	@Path("/overview")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public DumpOverviewList getOverview() {

		DumpOverviewList response = new DumpOverviewList();

		CivicDatabaseWorker cdw = new CivicDatabaseWorker();
		CivicOverview co = cdw.getCivicOverview();
		if (co != null) {
			response.getDump_overview().add(new DumpOverview(
					KnowledgeBaseEnum.CIVIC, co.getDate(), co.getGenes()));
		}

		EnsemblDatabaseWorker edw = new EnsemblDatabaseWorker();
		EnsemblOverview eo = edw.getEnsemblOverview();
		if (eo != null) {
			response.getDump_overview().add(new DumpOverview(
					KnowledgeBaseEnum.ENSEMBL, eo.getDate(), eo.getGenes()));
		}

		JAXDatabaseWorker jdw = new JAXDatabaseWorker();
		JAXOverview jo = jdw.getJAXOverview();
		if (jo != null) {
			response.getDump_overview().add(new DumpOverview(
					KnowledgeBaseEnum.JAX, jo.getDate(), jdw.getJAXOverview().getGenes()));
		}

		OncoKBAPIDatabaseService oncoKBService = new OncoKBAPIDatabaseService();
		OncoKBOverview oncoKBo = oncoKBService.getOncoKBOverview();
		if (oncoKBo != null) {
			response.getDump_overview()
					.add(new DumpOverview(KnowledgeBaseEnum.ONCOKB, oncoKBo.getDate(), oncoKBo.getGenes()));
		}

		ReactomeDatabaseWorker rdw = new ReactomeDatabaseWorker();
		ReactomOverview ro = rdw.getReactomOverview();
		if (ro != null) {
			response.getDump_overview().add(new DumpOverview(
					KnowledgeBaseEnum.REACTOME, ro.getDate(), ro.getGenes()));
		}

		return response;
	}

	@Path("/sync/all")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String, String> syncAll() {
		DataSynchronizer dataSynchronizer = new DataSynchronizer();
		Map<String, String> response = new HashMap<>();
		if (!dataSynchronizer.checkSynchronizingRunning()) {
		Thread newThread = new Thread(dataSynchronizer::synchronizeAll);
		newThread.start();
		response.put("Status", "Synchronization started.");
		} else {
			response.put("Status", "Synchronization already running.");
		}
		return response;
	}

	@Path("/sync/reactome")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String, String> syncReactome() {
		DataSynchronizer dataSynchronizer = new DataSynchronizer();
		Thread newThread = new Thread(() -> {
			try {
				dataSynchronizer.synchronizeReactome();
			} catch (Exception e) {
				LoggerService loggerService = new LoggerService();
				loggerService.saveLog("Error synchronizing reactome data by API",
						e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace()) + "}");
			}
		});
		newThread.start();
		Map<String, String> response = new HashMap<>();
		response.put("Status", "Synchronization for Reactome started.");
		return response;
	}

	@Path("/sync/civic")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String, String> syncCivic() {
		DataSynchronizer dataSynchronizer = new DataSynchronizer();
		Thread newThread = new Thread(() -> {
			try {
				dataSynchronizer.synchronizeCivic();
			} catch (Exception e) {
				LoggerService loggerService = new LoggerService();
				loggerService.saveLog("Error synchronizing civic data by API",
						e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace()) + "}");
			}
		});
		newThread.start();
		Map<String, String> response = new HashMap<>();
		response.put("Status", "Synchronization for CIViC started.");
		return response;
	}

	@Path("/sync/custom")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String, String> syncCustom() {
		DataSynchronizer dataSynchronizer = new DataSynchronizer();
		Thread newThread = new Thread(() -> {
			try {
				dataSynchronizer.synchronizeCustom();
			} catch (Exception e) {
				LoggerService loggerService = new LoggerService();
				loggerService.saveLog("Error synchronizing custom data by API",
						e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace()) + "}");
			}
		});
		newThread.start();
		Map<String, String> response = new HashMap<>();
		response.put("Status", "Synchronization for Custom Data started.");
		return response;
	}

	@Path("/sync/ensembl")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String, String> syncEnsembl() {
		DataSynchronizer dataSynchronizer = new DataSynchronizer();
		Thread newThread = new Thread(() -> {
			try {
				dataSynchronizer.synchronizeEnsembl();
			} catch (Exception e) {
				LoggerService loggerService = new LoggerService();
				loggerService.saveLog("Error synchronizing ensembl data by API",
						e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace()) + "}");
			}
		});
		newThread.start();
		Map<String, String> response = new HashMap<>();
		response.put("Status", "Synchronization for Ensembl started.");
		return response;
	}

	@Path("/sync/jax")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String, String> syncJAX() {
		DataSynchronizer dataSynchronizer = new DataSynchronizer();
		Thread newThread = new Thread(() -> {
			try {
				dataSynchronizer.synchronizeJAX();
			} catch (Exception e) {
				LoggerService loggerService = new LoggerService();
				loggerService.saveLog("Error synchronizing ckb-jax data by API",
						e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace()) + "}");
			}
		});
		newThread.start();
		Map<String, String> response = new HashMap<>();
		response.put("Status", "Synchronization for JAX-CKB started.");
		return response;
	}

	@Path("/sync/oncokb")
	@GET
	@Produces(MediaType.APPLICATION_JSON)
	public Map<String, String> syncOncoKB() {
		DataSynchronizer dataSynchronizer = new DataSynchronizer();
		Thread newThread = new Thread(() -> {
			try {
				dataSynchronizer.synchronizeOncoKBAPI();
			} catch (Exception e) {
				LoggerService loggerService = new LoggerService();
				loggerService.saveLog("Error synchronizing oncoKB data by API",
						e.getCause().toString() + " {Stack Trace: " + Arrays.toString(e.getStackTrace()) + "}");
			}
		});
		newThread.start();
		Map<String, String> response = new HashMap<>();
		response.put("Status", "Synchronization for OncoKB started.");
		return response;
	}
}
