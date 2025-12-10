package de.dkfz.esr.worker.masterwdb;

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

import com.fasterxml.jackson.databind.ObjectMapper;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import de.dkfz.esr.worker.masterwdb.worker.DataSynchronizer;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Worker {

  private static final Worker instance = new Worker();
  private static final Logger logger = LoggerFactory.getLogger(
      Worker.class);

  private Worker() {
    try {
      Class.forName("org.postgresql.Driver").newInstance();
      ServerConfig.initialize("de.dkfz.esr.worker.masterwdb");
      init();
    } catch (Exception e) {
      logger.error("An error occured while initializing the masterwdb worker", e);
    }
  }

  public static Worker get() {
    return instance;
  }

  /**
   * Mainly used for testing purposes
   */
  public static void main(String[] args) {
    try {
      DataSynchronizer dataSynchronizer = new DataSynchronizer();
			//    dataSynchronizer.synchronizeCivic();
//           dataSynchronizer.synchronizeCustom();
//            dataSynchronizer.synchronizeEnsembl();
//           dataSynchronizer.synchronizeReactome();
//      dataSynchronizer.synchronizeJAX();
      //	dataSynchronizer.synchronizeOncoKBAPI();
      boolean b = dataSynchronizer.checkSynchronizingRunning();
      String finished = "finished";
    } catch (Exception e) {
      logger.error("Error: ", e);
    }
  }

  /**
   * Initializes the worker, by performing a health check and preparing all necessary connections
   */
  public void init() {
    Configurator.setRootLevel(Level.DEBUG);
    ObjectMapper mapper = new ObjectMapper();
    mapper.findAndRegisterModules();
  }
}
