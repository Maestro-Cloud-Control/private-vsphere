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

import io.maestro3.agent.vsphere.dao.IVSphereTagsDao;
import io.maestro3.agent.vsphere.model.tag.VSphereTagModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.stereotype.Repository;

import java.util.Collections;
import java.util.List;


@Repository
public class VShpereTagsDao implements IVSphereTagsDao {
    private MongoTemplate template;

    @Autowired
    public VShpereTagsDao(MongoTemplate template) {
        this.template = template;
    }

    @Override
    public VSphereTagModel findByTagNameAndTagValue(String key, String value) {
        Criteria criteria = Criteria.where("tagName").is(value)
            .and("categoryName").is(key);
        return template.findOne(Query.query(criteria), VSphereTagModel.class);
    }

    @Override
    public VSphereTagModel findByTagId(String tagId) {
        Criteria criteria = Criteria.where("tagId").is(tagId);
        return template.findOne(Query.query(criteria), VSphereTagModel.class);
    }

    @Override
    public List<VSphereTagModel> findTagsByCategory(String key) {
        Criteria criteria = Criteria.where("categoryName").is(key);
        return template.find(Query.query(criteria), VSphereTagModel.class);
    }

    @Override
    public void save(VSphereTagModel tagModel) {
        template.save(tagModel);
    }
}
