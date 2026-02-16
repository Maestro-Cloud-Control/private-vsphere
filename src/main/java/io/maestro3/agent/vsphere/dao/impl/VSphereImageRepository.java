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

import io.maestro3.agent.model.base.PrivateCloudType;
import io.maestro3.agent.vsphere.dao.IVSphereImageRepository;
import io.maestro3.agent.vsphere.model.image.VsphereImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.List;


@Repository
// TODO: 7/20/2020 replace with repository
public class VSphereImageRepository implements IVSphereImageRepository {
    private static final String COLLECTION = "IsoImages";
    private MongoTemplate template;

    @Autowired
    public VSphereImageRepository(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public List<VsphereImage> findAll() {
        return template.findAll(VsphereImage.class);
    }

    @Override
    public List<VsphereImage> findImageForTenantInRegion(String vSphereTenant, String vSphereId) {
        Criteria criteria = Criteria.where("tenantId").is(vSphereTenant)
            .and("vSphereId").is(vSphereId);
        return template.find(Query.query(criteria), VsphereImage.class, COLLECTION);
    }

    @Override
    public List<VsphereImage> findByVSphereId(String vSphereId) {
        Criteria criteria = Criteria.where("vSphereId").is(vSphereId);
        return template.find(Query.query(criteria), VsphereImage.class, COLLECTION);
    }

    @Override
    public VsphereImage findImageForTenantInRegionByAlias(String vSphereTenant, String vSphereId, String alias) {
        Criteria criteria = Criteria.where("tenantId").is(vSphereTenant)
            .and("vSphereId").is(vSphereId)
            .and("alias").is(alias);
        return template.findOne(Query.query(criteria), VsphereImage.class, COLLECTION);
    }

    @Override
    public String findAlias(String tenant, String region, String id) {
        Criteria criteria = Criteria.where("tenantId").is(tenant)
            .and("vSphereId").is(region)
            .and("id").is(id);
        VsphereImage image = template.findOne(Query.query(criteria), VsphereImage.class, COLLECTION);
        return image == null ? null : image.getAlias();
    }

    @Override
    public void save(VsphereImage image) {
        template.save(image);
    }

    @Override
    public PrivateCloudType getCloud() {
        return PrivateCloudType.VSPHERE;
    }
}
