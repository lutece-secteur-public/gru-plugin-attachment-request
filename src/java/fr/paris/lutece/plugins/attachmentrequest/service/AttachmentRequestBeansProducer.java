/*
 * Copyright (c) 2002-2026, City of Paris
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

import java.util.Optional;

import org.eclipse.microprofile.config.inject.ConfigProperty;

import fr.paris.lutece.plugins.identitystore.v3.business.IHttpTransportProvider;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.service.HttpAccessTransport;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.service.IdentityTransportRest;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.service.ServiceContractTransportRest;
import fr.paris.lutece.plugins.identitystore.v3.web.service.IIdentityTransportProvider;
import fr.paris.lutece.plugins.identitystore.v3.web.service.IServiceContractTransportProvider;
import fr.paris.lutece.plugins.identitystore.v3.web.service.IdentityServiceExtended;
import fr.paris.lutece.plugins.identitystore.v3.web.service.ServiceContractService;
import fr.paris.lutece.portal.service.util.CdiHelper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Named;

/**
 * CDI producer of the identity store beans the Spring context of the plugin declared in v7, with the same names. The
 * transport a service uses is a bean name read from the configuration, so that a site can point it to the transport of
 * another plugin (for example mydashboard-identity.identity.httpAccess), as the Spring overrides of v7 did.
 */
@ApplicationScoped
public class AttachmentRequestBeansProducer
{
    public static final String BEAN_IDENTITYSTORE_TRANSPORT = "attachment-request.identitystore.httpAccessTransport";
    public static final String BEAN_IDENTITY_TRANSPORT_REST = "attachment-request.identity.httpAccess";
    public static final String BEAN_IDENTITYSTORE_SERVICE = "attachment-request.identitystore.service";
    public static final String BEAN_SERVICE_CONTRACT_TRANSPORT_REST = "attachment-request.serviceContract.httpAccess";
    public static final String BEAN_SERVICE_CONTRACT_SERVICE = "attachment-request.serviceContract.service";

    @Inject
    private Instance<IHttpTransportProvider> _httpTransports;

    @Inject
    private Instance<IIdentityTransportProvider> _identityTransports;

    @Inject
    private Instance<IServiceContractTransportProvider> _serviceContractTransports;

    /**
     * Produces the HTTP transport to the identity store API
     *
     * @param apiEndPointUrl
     *            the end point of the identity store API
     * @return the transport
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITYSTORE_TRANSPORT )
    public IHttpTransportProvider produceIdentityStoreTransport(
            @ConfigProperty( name = "attachment-request.identitystore.ApiEndPointUrl" ) Optional<String> apiEndPointUrl )
    {
        HttpAccessTransport transport = new HttpAccessTransport( );
        transport.setApiEndPointUrl( apiEndPointUrl.orElse( null ) );
        return transport;
    }

    /**
     * Produces the REST transport of the identities
     *
     * @param httpTransport
     *            the name of the HTTP transport bean
     * @return the transport
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITY_TRANSPORT_REST )
    public IIdentityTransportProvider produceIdentityTransportRest(
            @ConfigProperty( name = "attachment-request.identity.httpAccess.transport" ) Optional<String> httpTransport )
    {
        return new IdentityTransportRest( CdiHelper.resolve( _httpTransports, httpTransport.orElse( BEAN_IDENTITYSTORE_TRANSPORT ) ) );
    }

    /**
     * Produces the identity store service (extended: identity tasks)
     *
     * @param transport
     *            the name of the REST transport bean
     * @return the service
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_IDENTITYSTORE_SERVICE )
    public IdentityServiceExtended produceIdentityService(
            @ConfigProperty( name = "attachment-request.identitystore.service.transport" ) Optional<String> transport )
    {
        return new IdentityServiceExtended( CdiHelper.resolve( _identityTransports, transport.orElse( BEAN_IDENTITY_TRANSPORT_REST ) ) );
    }

    /**
     * Produces the REST transport of the service contracts
     *
     * @param httpTransport
     *            the name of the HTTP transport bean
     * @return the transport
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_SERVICE_CONTRACT_TRANSPORT_REST )
    public IServiceContractTransportProvider produceServiceContractTransportRest(
            @ConfigProperty( name = "attachment-request.serviceContract.httpAccess.transport" ) Optional<String> httpTransport )
    {
        return new ServiceContractTransportRest( CdiHelper.resolve( _httpTransports, httpTransport.orElse( BEAN_IDENTITYSTORE_TRANSPORT ) ) );
    }

    /**
     * Produces the service contract service
     *
     * @param transport
     *            the name of the REST transport bean
     * @return the service
     */
    @Produces
    @ApplicationScoped
    @Named( BEAN_SERVICE_CONTRACT_SERVICE )
    public ServiceContractService produceServiceContractService(
            @ConfigProperty( name = "attachment-request.serviceContract.service.transport" ) Optional<String> transport )
    {
        return new ServiceContractService( CdiHelper.resolve( _serviceContractTransports, transport.orElse( BEAN_SERVICE_CONTRACT_TRANSPORT_REST ) ) );
    }
}
