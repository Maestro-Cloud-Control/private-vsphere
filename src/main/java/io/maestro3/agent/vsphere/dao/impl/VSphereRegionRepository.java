/*
 * Copyright 2023 Maestro Cloud Control LLC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package io.maestro3.agent.vsphere.dao.impl;

import io.maestro3.agent.dao.BaseRegionDao;
import io.maestro3.agent.model.base.PrivateCloudType;
import io.maestro3.agent.vsphere.dao.IVSphereRegionRepository;
import io.maestro3.agent.vsphere.model.VSphere;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;


@Repository
public class VSphereRegionRepository extends BaseRegionDao<VSphere> implements IVSphereRegionRepository {

    @Autowired
    public VSphereRegionRepository(MongoTemplate template) {
        super(template, PrivateCloudType.VSPHERE);
    }
    @Override
    public VSphere findByClusterIdAndHostIdAndVmFolderId(String clusterId, String hostId, String folderId) {

        Criteria criteria = Criteria.where("clusterId").is(clusterId)
            .and("hostId").is(hostId)
            .and("vmFolder").is(folderId);
        return template.findOne(Query.query(criteria), VSphere.class, COLLECTION);
    }
}
