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
package fr.paris.lutece.plugins.attachmentrequest.web;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.lang3.StringUtils;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import fr.paris.lutece.plugins.attachmentrequest.business.AttachmentRequest;
import fr.paris.lutece.plugins.attachmentrequest.business.IdentityFormDTO;
import fr.paris.lutece.plugins.attachmentrequest.service.AttachmentRequestAsynchronousUploadHandler;
import fr.paris.lutece.plugins.attachmentrequest.service.AttachmentRequestService;
import fr.paris.lutece.plugins.attachmentrequest.service.listener.IAttachmentRequestListener;
import fr.paris.lutece.plugins.attachmentrequest.util.AttachmentRequestConstants;
import fr.paris.lutece.plugins.attachmentrequest.util.AttachmentRequestUtils;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.dto.common.IdentityDto;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.dto.contract.ServiceContractSearchResponse;
import fr.paris.lutece.plugins.identitystore.v3.web.rs.dto.task.IdentityTaskDto;
import fr.paris.lutece.plugins.verifybackurl.service.AuthorizedUrlService;
import fr.paris.lutece.portal.service.file.FileService;
import fr.paris.lutece.portal.service.file.FileServiceException;
import fr.paris.lutece.portal.service.i18n.I18nService;
import fr.paris.lutece.portal.service.security.LuteceUser;
import fr.paris.lutece.portal.service.security.UserNotSignedException;
import fr.paris.lutece.portal.service.upload.MultipartItem;
import fr.paris.lutece.portal.service.util.AppLogService;
import fr.paris.lutece.portal.util.mvc.commons.annotations.Action;
import fr.paris.lutece.portal.util.mvc.commons.annotations.View;
import fr.paris.lutece.portal.util.mvc.xpage.MVCApplication;
import fr.paris.lutece.portal.util.mvc.xpage.annotations.Controller;
import fr.paris.lutece.portal.web.cdi.mvc.Models;
import fr.paris.lutece.portal.web.xpages.XPage;
import fr.paris.lutece.util.ReferenceItem;
import fr.paris.lutece.util.ReferenceList;
import jakarta.enterprise.context.SessionScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import jakarta.inject.Named;
import jakarta.servlet.http.HttpServletRequest;

/**
 * Certification of the identity by attachments (identity documents): the form, the request in progress and the
 * confirmation. The application code of the calling service is kept in the session between the views and the action.
 */
@SessionScoped
@Named( "attachment-request.xpage." + AttachmentRequestXPage.XPAGE_NAME )
@Controller( xpageName = AttachmentRequestXPage.XPAGE_NAME, pageTitleI18nKey = "attachmentrequest.xpage.attachmentrequest.pageTitle", pagePathI18nKey = "attachmentrequest.xpage.attachmentrequest.pagePathLabel", securityTokenEnabled = true )
public class AttachmentRequestXPage extends MVCApplication
{
    public static final String XPAGE_NAME = "attachmentrequest";

    private static final long serialVersionUID = 7316503936900721541L;

    // Views
    private static final String VIEW_ATTACHMENT_REQUEST = "formAttachmentRequest";
    private static final String VIEW_SUCCESS_ATTACHMENT_REQUEST = "successAttachmentRequest";
    private static final String VIEW_IN_PROGRESS_ATTACHMENT_REQUEST = "inProgressAttachmentRequest";

    // Actions
    private static final String ACTION_ATTACHMENT_REQUEST = "doAttachmentRequest";

    // Templates
    private static final String TEMPLATE_ATTACHMENT_REQUEST_FORM = "skin/plugins/attachment-request/attachment_request_form.html";
    private static final String TEMPLATE_ATTACHMENT_REQUEST_SUCCESS = "skin/plugins/attachment-request/attachment_request_success.html";
    private static final String TEMPLATE_ATTACHMENT_REQUEST_IN_PROGRESS = "skin/plugins/attachment-request/attachment_request_in_progress.html";
    private static final String TEMPLATE_ATTACHMENT_REQUEST_UNAUTHORIZED = "skin/plugins/attachment-request/attachment_request_unauthorized.html";

    // Marks
    private static final String MARK_GENDER_LIST = "genderlist";
    private static final String MARK_IDENTITY = "identity";
    private static final String MARK_SERVICE_URL = "serviceUrl";
    private static final String MARK_DATE_ATTACHEMENT_REQUEST = "dateAttachmentRequest";
    private static final String MARK_HANDLER = "handler";
    private static final String MARK_LIST_FILES = "listFiles";
    private static final String MARK_CAN_SHOW_USERDATA_FORM = "canShowUserDataForm";
    private static final String MARK_CUSTOMER_ID = "customerId";

    // Parameters
    private static final String PARAMETER_CODE_APP = "appCode";
    private static final String PARAMETER_ATTACHMENTS = "attachments";

    private static final String ERROR_ATTACHMENTS = "attachments";

    @Inject
    private Models _models;

    @Inject
    private Instance<IAttachmentRequestListener> _listeners;

    @Inject
    private AttachmentRequestAsynchronousUploadHandler _handler;

    @Inject
    private FileService _fileService;

    @Inject
    private AuthorizedUrlService _authorizedUrlService;

    @Inject
    @ConfigProperty( name = "attachment-request.application.listref.gender" )
    private String _strGenderList;

    @Inject
    @ConfigProperty( name = "attachment-request.bucket.prefix" )
    private String _strBucketPrefix;

    private String _strAppCode;

    /**
     * The form of the attachment request
     *
     * @param request
     *            the request
     * @return the page
     * @throws UserNotSignedException
     *             if no user is signed in
     */
    @View( value = VIEW_ATTACHMENT_REQUEST, defaultView = true, securityTokenAction = ACTION_ATTACHMENT_REQUEST )
    public XPage getCertificationAttachment( HttpServletRequest request ) throws UserNotSignedException
    {
        IdentityFormDTO identityFormDTO = new IdentityFormDTO( );
        String strAppCode = request.getParameter( PARAMETER_CODE_APP );

        if ( _strAppCode == null || ( StringUtils.isNotEmpty( strAppCode ) && !strAppCode.equals( _strAppCode ) ) )
        {
            _strAppCode = strAppCode;
        }

        LuteceUser luteceUser = getAuthenticatedUser( request );
        IdentityDto identityDto = AttachmentRequestService.getIdentityByGuid( luteceUser.getName( ) );

        // No identity found (or the identity store unreachable): refused, as the action does
        if ( identityDto == null || !AttachmentRequestUtils.canProcessAttachmentRequest( identityDto, _strAppCode ) )
        {
            return getUnauthorizedPage( request );
        }

        if ( ( AttachmentRequestService.getIdentityTaskInProgress( identityDto.getCustomerId( ) ) != null
                || !AttachmentRequestService.getListAttachmentRequestByCuid( identityDto.getCustomerId( ) ).isEmpty( ) ) )
        {
            return redirectView( request, VIEW_IN_PROGRESS_ATTACHMENT_REQUEST );
        }

        identityFormDTO = AttachmentRequestUtils.convertToIdentityFormDTO( identityDto );
        _models.put( MARK_CAN_SHOW_USERDATA_FORM, AttachmentRequestUtils.canShowUserDataForm( identityDto ) );
        putServiceUrl( request );
        _models.put( MARK_HANDLER, _handler );
        _models.put( MARK_LIST_FILES, _handler.getListUploadedFiles( PARAMETER_ATTACHMENTS, request.getSession( ) ) );
        _models.put( MARK_GENDER_LIST, getGenderList( ) );
        _models.put( MARK_IDENTITY, identityFormDTO );

        return getXPage( TEMPLATE_ATTACHMENT_REQUEST_FORM, getLocale( request ) );
    }

    /**
     * Creates the attachment request: updates the identity when the user may change it, stores the attachments
     *
     * @param request
     *            the request
     * @return the page
     * @throws UserNotSignedException
     *             if no user is signed in
     */
    @Action( ACTION_ATTACHMENT_REQUEST )
    public XPage doCertificationAttachment( HttpServletRequest request ) throws UserNotSignedException
    {
        LuteceUser luteceUser = getAuthenticatedUser( request );
        IdentityFormDTO identityFormDTO = new IdentityFormDTO( );

        try
        {
            Map<String, String> hashErrors = new HashMap<>( );
            IdentityDto identityDto = AttachmentRequestService.getIdentityByGuid( luteceUser.getName( ) );

            if ( identityDto == null || !AttachmentRequestUtils.canProcessAttachmentRequest( identityDto, _strAppCode ) )
            {
                return getUnauthorizedPage( request );
            }

            boolean canShowUserDataForm = AttachmentRequestUtils.canShowUserDataForm( identityDto );

            if ( canShowUserDataForm )
            {
                populate( identityFormDTO, request );
                hashErrors.putAll( AttachmentRequestUtils.checkIdentityForm( identityFormDTO ) );
            }

            if ( CollectionUtils.isEmpty( _handler.getListUploadedFiles( PARAMETER_ATTACHMENTS, request.getSession( ) ) ) )
            {
                hashErrors.put( ERROR_ATTACHMENTS, I18nService.getLocalizedString( AttachmentRequestConstants.MESSAGE_ERROR_ATTACHMENT, getLocale( request ) ) );
            }

            if ( !hashErrors.isEmpty( ) )
            {
                hashErrors.forEach( ( strField, strMessage ) -> addError( strMessage, strField ) );
                return redirectView( request, VIEW_ATTACHMENT_REQUEST );
            }

            if ( AttachmentRequestService.getIdentityTaskInProgress( identityDto.getCustomerId( ) ) != null
                    || !AttachmentRequestService.getListAttachmentRequestByCuid( identityDto.getCustomerId( ) ).isEmpty( ) )
            {
                return redirectView( request, VIEW_IN_PROGRESS_ATTACHMENT_REQUEST );
            }

            if ( canShowUserDataForm )
            {
                AttachmentRequestUtils.updateIdentityDto( identityDto, identityFormDTO );

                String strUrlSuspiciousIdentity = checkSuspiciousIdentity( request, identityDto );

                if ( StringUtils.isNotEmpty( strUrlSuspiciousIdentity ) )
                {
                    return redirect( request, strUrlSuspiciousIdentity );
                }

                AttachmentRequestUtils.keepOnlyModifiedAttributes( identityDto );

                // Nothing changed: no update (the identity store refuses an empty change request)
                if ( CollectionUtils.isNotEmpty( identityDto.getAttributes( ) ) )
                {
                    AttachmentRequestService.updateIdentity( identityDto.getCustomerId( ), identityDto );
                }
            }

            storeFiles( request, identityDto.getCustomerId( ) );
            notifyUser( luteceUser.getName( ) );
        }
        catch( Exception e )
        {
            AppLogService.error( "An error occurred while creating the attachment request for user guid {} ", luteceUser.getName( ), e );
            addError( I18nService.getLocalizedString( AttachmentRequestConstants.MESSAGE_ERROR_TECHNICAL, getLocale( request ) ) );
            return redirectView( request, VIEW_ATTACHMENT_REQUEST );
        }

        return redirectView( request, VIEW_SUCCESS_ATTACHMENT_REQUEST );
    }

    /**
     * The URL of the suspicious identity page a listener gives, empty when no listener finds one
     *
     * @param request
     *            the request
     * @param identityDto
     *            the identity
     * @return the URL
     */
    private String checkSuspiciousIdentity( HttpServletRequest request, IdentityDto identityDto )
    {
        for ( IAttachmentRequestListener listener : _listeners )
        {
            if ( listener.containsSuspiciousIdentities( identityDto ) )
            {
                return listener.getUrlSuspiciousIdentity( identityDto, request, _strAppCode );
            }
        }

        return StringUtils.EMPTY;
    }

    /**
     * Stores the uploaded files in the default file store and registers one attachment request per file
     *
     * @param request
     *            the request
     * @param strCustomerId
     *            the customer id
     * @throws FileServiceException
     *             if a file cannot be stored
     */
    private void storeFiles( HttpServletRequest request, String strCustomerId ) throws FileServiceException
    {
        List<MultipartItem> listFileItems = _handler.getListUploadedFiles( PARAMETER_ATTACHMENTS, request.getSession( ) );
        ServiceContractSearchResponse serviceContractSearchResponse = AttachmentRequestService.getActiveServiceContract( _strAppCode );
        String strClientCode = serviceContractSearchResponse.getServiceContract( ).getClientCode( );
        String strBucket = ( _strBucketPrefix + strClientCode.substring( 0, 3 ) ).toLowerCase( );

        for ( MultipartItem fileItem : listFileItems )
        {
            String idFile = _fileService.getFileStoreServiceProvider( ).storeFileItem( fileItem );
            AttachmentRequest attachmentRequest = new AttachmentRequest( );
            attachmentRequest.setCustomerId( strCustomerId );
            attachmentRequest.setIdFile( Integer.parseInt( idFile ) );
            attachmentRequest.setClientCode( strClientCode );
            attachmentRequest.setProviderName( strBucket );
            AttachmentRequestService.createAttachmentRequest( attachmentRequest );
        }

        _handler.removeSessionFiles( request.getSession( ) );
    }

    /**
     * Notifies the listeners that the user sent an attachment request
     *
     * @param strGuid
     *            the guid of the user
     */
    private void notifyUser( String strGuid )
    {
        _listeners.forEach( l -> l.notifyUser( strGuid ) );
    }

    /**
     * The confirmation
     *
     * @param request
     *            the request
     * @return the page
     * @throws UserNotSignedException
     *             if no user is signed in
     */
    @View( VIEW_SUCCESS_ATTACHMENT_REQUEST )
    public XPage getSuccessCertificationAttachment( HttpServletRequest request ) throws UserNotSignedException
    {
        getAuthenticatedUser( request );
        putServiceUrl( request );

        return getXPage( TEMPLATE_ATTACHMENT_REQUEST_SUCCESS, getLocale( request ) );
    }

    /**
     * The request in progress
     *
     * @param request
     *            the request
     * @return the page
     * @throws UserNotSignedException
     *             if no user is signed in
     */
    @View( VIEW_IN_PROGRESS_ATTACHMENT_REQUEST )
    public XPage getInProgressCertificationAttachment( HttpServletRequest request ) throws UserNotSignedException
    {
        LuteceUser luteceUser = getAuthenticatedUser( request );
        IdentityDto identityDto = AttachmentRequestService.getIdentityByGuid( luteceUser.getName( ) );

        if ( identityDto != null )
        {
            IdentityTaskDto identityTaskDto = AttachmentRequestService.getIdentityTaskInProgress( identityDto.getCustomerId( ) );

            if ( identityTaskDto != null )
            {
                _models.put( MARK_DATE_ATTACHEMENT_REQUEST, identityTaskDto.getCreationDate( ) );
            }
            else
            {
                List<AttachmentRequest> listAttachmentRequest = AttachmentRequestService.getListAttachmentRequestByCuid( identityDto.getCustomerId( ) );

                if ( !listAttachmentRequest.isEmpty( ) )
                {
                    _models.put( MARK_DATE_ATTACHEMENT_REQUEST, listAttachmentRequest.get( 0 ).getDateCreation( ) );
                }
            }
            _models.put( MARK_CUSTOMER_ID, identityDto.getCustomerId( ) );
        }
        putServiceUrl( request );

        return getXPage( TEMPLATE_ATTACHMENT_REQUEST_IN_PROGRESS, getLocale( request ) );
    }

    /**
     * The page refusing the access
     *
     * @param request
     *            the request
     * @return the page
     */
    private XPage getUnauthorizedPage( HttpServletRequest request )
    {
        putServiceUrl( request );

        return getXPage( TEMPLATE_ATTACHMENT_REQUEST_UNAUTHORIZED, getLocale( request ) );
    }

    /**
     * Puts the back URL of the calling service in the model
     *
     * @param request
     *            the request
     */
    private void putServiceUrl( HttpServletRequest request )
    {
        String strBackUrl = _authorizedUrlService.getServiceBackUrl( request );

        if ( !StringUtils.isEmpty( strBackUrl ) )
        {
            _models.put( MARK_SERVICE_URL, strBackUrl );
        }
    }

    /**
     * The genders, from the property attachment-request.application.listref.gender
     *
     * @return the list
     */
    private ReferenceList getGenderList( )
    {
        ReferenceList lstGenderList = new ReferenceList( );
        int i = 0;

        for ( String sItem : _strGenderList.split( ";" ) )
        {
            ReferenceItem refItm = new ReferenceItem( );
            refItm.setName( sItem );
            refItm.setCode( String.valueOf( i ) );
            lstGenderList.add( refItm );
            i++;
        }

        return lstGenderList;
    }

    /**
     * The signed in user
     *
     * @param request
     *            the request
     * @return the user
     * @throws UserNotSignedException
     *             if no user is signed in
     */
    private LuteceUser getAuthenticatedUser( HttpServletRequest request ) throws UserNotSignedException
    {
        LuteceUser luteceUser = getRegistredUser( request );

        if ( luteceUser == null )
        {
            throw new UserNotSignedException( );
        }

        return luteceUser;
    }
}
