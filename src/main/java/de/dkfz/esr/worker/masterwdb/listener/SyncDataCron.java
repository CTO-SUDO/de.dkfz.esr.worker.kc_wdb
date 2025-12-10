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

import de.dkfz.esr.worker.masterwdb.worker.DataSynchronizer;
import org.quartz.Job;
import org.quartz.JobExecutionContext;

public class SyncDataCron implements Job {

	public void execute(JobExecutionContext context) {
		DataSynchronizer dataSynchronizer = new DataSynchronizer();
		dataSynchronizer.synchronizeAll();
	}
}
