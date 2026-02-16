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

package io.maestro3.agent.vsphere.service;

import io.maestro3.agent.model.base.ResourceTag;
import io.maestro3.agent.util.ManagementUtils;
import io.maestro3.agent.util.TagUtils;
import io.maestro3.agent.vsphere.client.IVSphereHttpClient;
import io.maestro3.agent.vsphere.client.VSphereApiConstants;
import io.maestro3.agent.vsphere.dao.IInstanceRepository;
import io.maestro3.agent.vsphere.dao.IVSphereTagsDao;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.VSphereTenant;
import io.maestro3.agent.vsphere.model.VSphereVM;
import io.maestro3.agent.vsphere.model.request.AttachedTagsRequest;
import io.maestro3.agent.vsphere.model.request.CreateCategoryRequest;
import io.maestro3.agent.vsphere.model.request.CreateTagRequest;
import io.maestro3.agent.vsphere.model.request.TagAssociableType;
import io.maestro3.agent.vsphere.model.request.TagAssociationRequest;
import io.maestro3.agent.vsphere.model.request.TagCardinality;
import io.maestro3.agent.vsphere.model.request.VSphereResourceType;
import io.maestro3.agent.vsphere.model.response.BaseResponse;
import io.maestro3.agent.vsphere.model.tag.VSphereTagModel;
import io.maestro3.sdk.internal.util.CollectionUtils;
import io.maestro3.sdk.internal.util.JsonUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;



@Service
public class VSphereTagsService implements IVSphereTagsService {

    private static final String DESCRIPTION = "Created by CloudMaster";

    private IVSphereTagsDao tagsDao;
    private IInstanceRepository vmRepository;
    private IVSphereHttpClient httpClient;

    @Autowired
    public VSphereTagsService(IVSphereTagsDao tagsDao, IVSphereHttpClient httpClient, IInstanceRepository vmRepository) {
        this.tagsDao = tagsDao;
        this.vmRepository = vmRepository;
        this.httpClient = httpClient;

    }

    @Override
    public VSphereVM updateTags(VSphereTenant tenant, VSphere region, VSphereVM vm, Map<String, String> tags) {
        ManagementUtils.isManagementAvailable(region, tenant);
        VSphereVM vmWithUpdatedTags = TagUtils.mergeTags(vm, tags);
        processNewVmTags(region, vmWithUpdatedTags);
        return vmWithUpdatedTags;
    }

    @Override
    public VSphereVM removeTags(VSphereTenant tenant, VSphere region, VSphereVM vm, Set<String> tagKeys) {
        ManagementUtils.isManagementAvailable(region, tenant);
        VSphereVM vmWithUpdatedTags = TagUtils.removeTagsByKeys(vm, tagKeys);
        processNewVmTags(region, vmWithUpdatedTags);
        return vmWithUpdatedTags;
    }

    @Override
    public List<String> getAttachedTagIds(VSphere region, String nativeId) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        AttachedTagsRequest request = new AttachedTagsRequest()
            .add(nativeId, VSphereResourceType.VM);
        String response = httpClient.doPost(region.getServer() + VSphereApiConstants.Tags.ATTACHED_TAGS, region, headers, request);
        BaseResponse<List<String>> tagsResponse = JsonUtils.parseJson(response, BaseResponse.STRING_LIST_REFERENCE);
        return tagsResponse.getValue();
    }

    @Override
    public List<String> getAvailableTags(VSphere region) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doGet(region.getServer() + VSphereApiConstants.Tags.CREATE_TAG, region, headers);
        return JsonUtils.parseJson(response, BaseResponse.STRING_LIST_REFERENCE).getValue();
    }

    @Override
    public List<ResourceTag> processTags(VSphere sphere, List<String> tags) {
        List<ResourceTag> processedTags = new ArrayList<>();
        for (String tag : tags) {
            VSphereTagModel tagModel = tagsDao.findByTagId(tag);
            if (tagModel != null) {
                processedTags.add(new ResourceTag(tagModel.getCategoryName(), tagModel.getTagName()));
                continue;
            }
            tagModel = describeTagValue(sphere, tag);
            List<VSphereTagModel> tagsByCategory = tagsDao.findTagsByCategory(tagModel.getCategoryId());
            if (CollectionUtils.isNotEmpty(tagsByCategory)) {
                VSphereTagModel tagFromCategory = tagsByCategory.get(0);
                tagModel.setOur(tagFromCategory.isOur());
                tagModel.setCategoryType(tagFromCategory.getCategoryType());
                tagModel.setCategoryName(tagFromCategory.getCategoryName());
            } else {
                tagModel = describeTagCategory(sphere, tagModel);
            }
            tagsDao.save(tagModel);
            processedTags.add(new ResourceTag(tagModel.getCategoryName(), tagModel.getTagName()));
        }
        return processedTags;
    }

    private void processNewVmTags(VSphere region, VSphereVM vmWithUpdatedTags) {
        List<ResourceTag> newTags = vmWithUpdatedTags.getTags();
        List<String> existingTagIds = getAttachedTagIds(region, vmWithUpdatedTags.getNativeId());
        List<String> toAttach = new ArrayList<>();
        for (ResourceTag tag : newTags) {
            VSphereTagModel tagModel = tagsDao.findByTagNameAndTagValue(tag.getKey(), tag.getValue());
            if (tagModel == null) { // tag with name tag.getValue() not exist in category tag.getKey() need to create
                tagModel = createTag(region, tag);
            }
            toAttach.add(tagModel.getTagId());
        }
        List<String> toDetach = existingTagIds.stream()
            .filter(t -> !toAttach.contains(t))
            .collect(Collectors.toList());
        toAttach.removeIf(existingTagIds::contains);
        detachTagsFromVm(region, vmWithUpdatedTags.getNativeId(), toDetach);
        attachTagsToVm(region, vmWithUpdatedTags.getNativeId(), toAttach);
        vmRepository.save(vmWithUpdatedTags);
    }

    private void attachTagsToVm(VSphere region, String nativeId, List<String> tagsId) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        TagAssociationRequest request = new TagAssociationRequest(nativeId, TagAssociableType.VM.getType(), tagsId);
        String response = httpClient.doPost(region.getServer() + VSphereApiConstants.Tags.ATTACH_TAGS, region, headers, request);
        Map<String, Object> responseMap = JsonUtils.parseJson(response, BaseResponse.MAP_WRAPPER_REFERENCE).getValue();
    }

    private void detachTagsFromVm(VSphere region, String nativeId, List<String> tagsId) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        TagAssociationRequest request = new TagAssociationRequest(nativeId, TagAssociableType.VM.getType(), tagsId);
        String response = httpClient.doPost(region.getServer() + VSphereApiConstants.Tags.DETACH_TAGS, region, headers, request);
        Map<String, Object> responseMap = JsonUtils.parseJson(response, BaseResponse.MAP_WRAPPER_REFERENCE).getValue();
    }

    private VSphereTagModel createTag(VSphere region, ResourceTag tag) {
        List<VSphereTagModel> tagsByCategory = tagsDao.findTagsByCategory(tag.getKey());
        VSphereTagModel newTag;
        if (CollectionUtils.isEmpty(tagsByCategory)) {//category with name tag.getKey() not exist or not described
            newTag = createCategory(region, tag.getKey());//handle 400 error(category exist)
        } else {
            VSphereTagModel existingTagInCategory = tagsByCategory.get(0);
            newTag = new VSphereTagModel();
            newTag.setCategoryId(existingTagInCategory.getCategoryId());
            newTag.setCategoryName(existingTagInCategory.getCategoryName());
            newTag.setCategoryType(existingTagInCategory.getCategoryType());
        }
        return createTagInCategory(region, tag.getValue(), newTag);
    }

    private VSphereTagModel createTagInCategory(VSphere region, String tagName, VSphereTagModel tagModel) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        CreateTagRequest tagRequest = new CreateTagRequest(tagName, DESCRIPTION, tagModel.getCategoryId());
        String response = httpClient.doPost(region.getServer() + VSphereApiConstants.Tags.CREATE_TAG, region, headers, tagRequest);
        BaseResponse<String> tagId = JsonUtils.parseJson(response, BaseResponse.STRING_WRAPPER_REFERENCE);
        tagModel.setTagId(tagId.getValue());
        tagModel.setTagName(tagName);
        tagsDao.save(tagModel);
        return tagModel;
    }

    private VSphereTagModel describeTagValue(VSphere region, String tagId) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doGet(region.getServer() + VSphereApiConstants.Tags.DESCRIBE_TAG_INFO + tagId, region, headers);
        Map<String, Object> tagParams = JsonUtils.parseJson(response, BaseResponse.MAP_WRAPPER_REFERENCE).getValue();
        VSphereTagModel model = new VSphereTagModel();
        model.setCategoryId((String) tagParams.get("category_id"));
        model.setTagName((String) tagParams.get("name"));
        model.setTagId((String) tagParams.get("id"));
        return model;
    }

    private VSphereTagModel describeTagCategory(VSphere region, VSphereTagModel tagModel) {
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doGet(region.getServer() + VSphereApiConstants.Tags.DESCRIBE_CATEGORY_INFO + tagModel.getCategoryId(), region, headers);
        Map<String, Object> tagParams = JsonUtils.parseJson(response, BaseResponse.MAP_WRAPPER_REFERENCE).getValue();
        tagModel.setCategoryName((String) tagParams.get("name"));
        tagModel.setCategoryType((String) tagParams.get("cardinality"));
        return tagModel;
    }

    private VSphereTagModel createCategory(VSphere region, String name) {
        CreateCategoryRequest request = new CreateCategoryRequest(name, DESCRIPTION, TagCardinality.SINGLE, TagAssociableType.VM);
        HashMap<String, String> headers = new HashMap<>();
        headers.put(VSphereApiConstants.CONTENT_TYPE_HEADER, VSphereApiConstants.APPLICATION_JSON);
        String response = httpClient.doPost(region.getServer() + VSphereApiConstants.Tags.CREATE_TAG_CATEGORY, region, headers, request);
        BaseResponse<String> categoryId = JsonUtils.parseJson(response, BaseResponse.STRING_WRAPPER_REFERENCE);
        VSphereTagModel tagModel = new VSphereTagModel();
        tagModel.setCategoryName(name);
        tagModel.setCategoryType(TagCardinality.SINGLE.name());
        tagModel.setCategoryId(categoryId.getValue());
        tagModel.setOur(true);
        return tagModel;
    }
}
