package de.dkfz.esr.worker.masterwdb.listener;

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
import de.dkfz.esr.transmissionlibrary.exceptions.ESRException;
import de.dkfz.esr.transmissionlibrary.utility.OS_Identifier;
import de.dkfz.esr.transmissionlibrary.utility.StringUtil;
import de.dkfz.esr.worker.masterwdb.configUtil.ServerConfig;
import java.nio.file.FileSystems;
import java.sql.Driver;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Date;
import java.util.Enumeration;
import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import javax.servlet.annotation.WebListener;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.quartz.CronScheduleBuilder;
import org.quartz.JobBuilder;
import org.quartz.JobDetail;
import org.quartz.Scheduler;
import org.quartz.SchedulerFactory;
import org.quartz.Trigger;
import org.quartz.TriggerBuilder;
import org.quartz.impl.StdSchedulerFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Initializes the application:
 * <p>
 * * loads the driver * loads all config files.
 *
 * @see ServletContextListener
 */
@WebListener
public class ServletListener implements ServletContextListener {

	private final Logger logger = LoggerFactory.getLogger(
			ServletListener.class);

	/**
	 * Context initialized.
	 *
	 * @param event the event
	 * @see ServletContextListener#contextInitialized(ServletContextEvent)
	 */
	@Override
	public void contextInitialized(ServletContextEvent event) {
		try {
			String projectName = event.getServletContext().getInitParameter("projectName");
			if (StringUtil.isEmpty(projectName)) {
				projectName = "de.dkfz.esr.worker.masterwdb";
			}
			Class.forName("org.postgresql.Driver").newInstance();
			Configurator.initialize(null,
					OS_Identifier.get().getDefaultFilePath() + "KC_WDB" + FileSystems.getDefault()
							.getSeparator() + "wdb_log4j2.xml");
			Configurator.setRootLevel(Level.DEBUG);
			ServerConfig.initialize(projectName);
			ObjectMapper mapper = new ObjectMapper();
			mapper.findAndRegisterModules();
			if (ServerConfig.get().getConfig().getBase().getCreateSynchronizeCron() != null
					&& !ServerConfig.get().getConfig().getBase().getCreateSynchronizeCron().isEmpty()) {
				createSyncCron();
			}
			logger.info("Context initialized");
		} catch (Exception e) {
			logger.error("Exception in Knowledge Worker initialization with servlet.", e);
		}
	}

	/**
	 * close driver, when app is stopped
	 */
	@Override
	public void contextDestroyed(ServletContextEvent sce) {
		Enumeration<Driver> drivers = DriverManager.getDrivers();
		try {
			while (drivers.hasMoreElements()) {
				Driver driver = drivers.nextElement();
				if (driver != null) {
					DriverManager.deregisterDriver(driver);
					logger.info("Unregistering driver " + driver);
				}
			}
		} catch (SQLException e) {
			logger.error("SQLException in ServletListener", e);
		}
	}


	private void createSyncCron() throws ESRException {
		try {
			SchedulerFactory factory = new StdSchedulerFactory();
			Scheduler sched = factory.getScheduler();
			JobDetail job = JobBuilder.newJob(SyncDataCron.class)
					.withIdentity("Create_sync_Job", "Sync_data").build();
			String cronSchedule = ServerConfig.get().getConfig().getBase().getCreateSynchronizeCron();
			Trigger trigger = TriggerBuilder
					.newTrigger().withIdentity("Create_sync_Job", "Sync_data")
					.startAt(new Date(System.currentTimeMillis()))
					.withSchedule(CronScheduleBuilder.cronSchedule(cronSchedule))
					.build();
			sched.scheduleJob(job, trigger);
			sched.start();
			logger.info("Data sync scheduler starts");
		} catch (Exception e) {
			throw new ESRException("Can create schedule to refresh pool cache.", e);
		}
	}
}
