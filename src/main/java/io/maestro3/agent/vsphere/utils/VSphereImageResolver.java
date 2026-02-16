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

package io.maestro3.agent.vsphere.utils;

import io.maestro3.agent.model.base.IRegion;
import io.maestro3.agent.model.base.PrivateCloudType;
import io.maestro3.agent.util.IImageResolver;
import io.maestro3.agent.vsphere.dao.IVSphereImageRepository;
import io.maestro3.agent.vsphere.model.DeployType;
import io.maestro3.agent.vsphere.model.VSphere;
import io.maestro3.agent.vsphere.model.image.VsphereImage;
import io.maestro3.sdk.internal.util.StringUtils;
import io.maestro3.sdk.v3.model.SdkCloud;
import io.maestro3.sdk.v3.model.image.SdkImage;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;


@Component
public class VSphereImageResolver implements IImageResolver {

    private IVSphereImageRepository templateRepository;

    @Autowired
    public VSphereImageResolver(IVSphereImageRepository templateRepository) {
        this.templateRepository = templateRepository;
    }

    @Override
    public List<SdkImage> toSdkImages(IRegion region) {
        List<VsphereImage> templates = new ArrayList<>(templateRepository.findByVSphereId(region.getId()));
        List<SdkImage> images = new ArrayList<>();
        for (VsphereImage template : templates) {
            if (StringUtils.isNotBlank(template.getAlias())) {
                SdkImage sdkImage = new SdkImage();
                sdkImage.setRegion(region.getRegionAlias());
                sdkImage.setAlias(template.getAlias());
                sdkImage.setName(template.getName());
                sdkImage.setDescription(template.getAlias());
                sdkImage.setOsType(template.getPlatformType().getFullLabel());
                sdkImage.setImageType("PUBLIC");
                sdkImage.setCloud(SdkCloud.VSPHERE);
                images.add(sdkImage);
            }
        }
        return images;
    }


    @Override
    public PrivateCloudType getCloud() {
        return PrivateCloudType.VSPHERE;
    }
}
