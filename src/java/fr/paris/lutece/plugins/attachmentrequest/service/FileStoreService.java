/*
 * Copyright (c) 2002-2025, City of Paris
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions
 * are met:
 *
 *  1. Redistributions of source code must retain the above copyright notice
 *     and the following disclaimer.
 *
 *  2. Redistributions in binary form must reproduce the above copyright notice
 *     and the following disclaimer in the documentation and/or other materials
 *     provided with the distribution.
 *
 *  3. Neither the name of 'Mairie de Paris' nor 'Lutece' nor the names of its
 *     contributors may be used to endorse or promote products derived from
 *     this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDERS OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
 *
 * License 1.0
 */
package fr.paris.lutece.plugins.attachmentrequest.service;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import fr.paris.lutece.plugins.sthree.service.file.implementation.S3StorageFileService;
import fr.paris.lutece.portal.service.file.IFileDownloadUrlService;
import fr.paris.lutece.portal.service.file.IFileRBACService;
import fr.paris.lutece.portal.service.file.IFileStoreServiceProvider;
import fr.paris.lutece.portal.service.util.CdiHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/**
 * S3 file stores of the attachment requests: one store per bucket, built on demand with the S3 settings of plugin-s3
 */
@ApplicationScoped
public class FileStoreService
{
    /** Bean of plugin-s3 v8 (named s3FileDownloadUrlService in v7) */
    private static final String DEFAULT_DOWNLOAD_SERVICE = "sthree.s3FileDownloadUrlService";
    private static final String DEFAULT_RBAC_SERVICE = "defaultFileRBACService";

    private final Map<String, IFileStoreServiceProvider> _mapFileStoreProvider = new ConcurrentHashMap<>( );

    @Inject
    @ConfigProperty( name = "attachment-request.s3.downloadService", defaultValue = DEFAULT_DOWNLOAD_SERVICE )
    private String _strDownloadServiceName;

    @Inject
    @ConfigProperty( name = "attachment-request.s3.rbacService", defaultValue = DEFAULT_RBAC_SERVICE )
    private String _strRbacServiceName;

    @Inject
    @ConfigProperty( name = "s3Url" )
    private Optional<String> _s3Url;

    @Inject
    @ConfigProperty( name = "s3Key" )
    private Optional<String> _s3Key;

    @Inject
    @ConfigProperty( name = "s3Password" )
    private Optional<String> _s3Password;

    @Inject
    @ConfigProperty( name = "s3DefaultFilePath" )
    private Optional<String> _s3DefaultFilePath;

    @Inject
    @ConfigProperty( name = "s3ForcePathStyle" )
    private Optional<String> _s3ForcePathStyle;

    @Inject
    @ConfigProperty( name = "s3Region" )
    private Optional<String> _s3Region;

    @Inject
    @ConfigProperty( name = "s3ChecksumAlgorithm" )
    private Optional<String> _s3ChecksumAlgorithm;

    @Inject
    @ConfigProperty( name = "s3ProxyHost" )
    private Optional<String> _s3ProxyHost;

    @Inject
    @ConfigProperty( name = "s3ProxyUsername" )
    private Optional<String> _s3ProxyUsername;

    @Inject
    @ConfigProperty( name = "s3ProxyPassword" )
    private Optional<String> _s3ProxyPassword;

    @Inject
    @ConfigProperty( name = "s3RequestTimeout" )
    private Optional<String> _s3RequestTimeout;

    @Inject
    @ConfigProperty( name = "s3ConnectionTimeout" )
    private Optional<String> _s3ConnectionTimeout;

    /**
     * The file store of a bucket
     *
     * @param strFileStoreServiceProviderName
     *            the bucket
     * @return the file store
     */
    public IFileStoreServiceProvider getFileStoreServiceProvider( String strFileStoreServiceProviderName )
    {
        return _mapFileStoreProvider.computeIfAbsent( strFileStoreServiceProviderName.toLowerCase( ), this::createS3StorageFileService );
    }

    /**
     * Builds the S3 file store of a bucket
     *
     * @param strBucket
     *            the bucket
     * @return the file store
     */
    private IFileStoreServiceProvider createS3StorageFileService( String strBucket )
    {
        S3StorageFileService s3StorageFileService = new S3StorageFileService( CdiHelper.getReference( IFileDownloadUrlService.class, _strDownloadServiceName ),
                CdiHelper.getReference( IFileRBACService.class, _strRbacServiceName ), _s3Url.orElse( "" ), strBucket, _s3Key.orElse( "" ),
                _s3Password.orElse( "" ), _s3DefaultFilePath.orElse( "" ), _s3ForcePathStyle.orElse( "" ), _s3Region.orElse( "" ),
                _s3ChecksumAlgorithm.orElse( "" ), _s3ProxyHost.orElse( "" ), _s3ProxyUsername.orElse( "" ), _s3ProxyPassword.orElse( "" ),
                _s3RequestTimeout.orElse( "" ), _s3ConnectionTimeout.orElse( "" ) );
        s3StorageFileService.setName( strBucket );

        return s3StorageFileService;
    }
}
