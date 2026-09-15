import React, {useEffect, useState} from 'react'
import { listTrackDays } from '../services/TrackDayService'
import Table from 'react-bootstrap/Table'; 

const ListTrackDaysComponent = () => {

    const [trackDays, setTrackDays] = useState([])

    useEffect(() => {
        listTrackDays().then((response) => {
            setTrackDays(response.data);
        }).catch(error => {
            console.error(error);
        })
    }, [])

    const [expandedRowId, setExpandedRowId] = useState(null);
    
    const toggleSection = (id) => {
        setExpandedRowId(expandedRowId === id ? null : id);
    };




    
  return (
    <section className='container'>
        <h2></h2>
        <Table hover className='table table-striped table-bordered'>
            <thead>
                <tr>
                    <th>Track Date</th>
                    <th>Track</th>
                    <th>Motorcycle</th>
                    <th># Sessions</th>
                    <th># Laps</th>
                </tr>
            </thead>
            <tbody>
                {
                    trackDays.map(track => (
                        <React.Fragment key = {track.trackDayId}>
                            <tr>
                            <td onClick={() => toggleSection(track.trackDayId)}>{track.trackDate}</td>
                            <td>{track.track}</td>
                            <td>{track.motorcycle}</td>
                            <td>5</td>
                            <td>25</td>
                            </tr>
                            {expandedRowId === track.trackDayId && (
                                <tr>
                                    <td colspan="5" class="text-center">
                                        <div>
                                            <img src="/src/assets/njmp.jpg" alt="njmp-thunderbolt-track" width="600" height="300" />
                                            <p>???</p>
                                            <p>{track.motorcycle}</p>



        <td colspan="5" class="d-flex justify-content-center align-middle">
            <table class="table table-sm table-bordered w-auto">
            <thead>
                <tr>
                    <th>Session #</th>
                    <th></th>
                </tr>
            </thead>
            <tbody>
                <tr>
                <td></td>
                <td>
                    <td colspan="5" class="d-flex justify-content-center align-middle">
                                        <table class="table table-sm table-bordered w-auto">
                                            <thead>
                                                <tr>
                                                    <th>Lap #</th>
                                                    <th>Seconds</th>
                                                </tr>
                                            </thead>
                                            <tbody>
                                                <tr>
                                                    <td>...</td>
                                                    <td>...</td>
                                                </tr>
                                            </tbody>
                                        </table>
                    </td>                    
                </td>
                </tr>
            </tbody>
            </table>
      </td>






                                        </div>
                                    </td>
                                </tr>
                            
                        )}
                        </React.Fragment>
                ))}
            </tbody>
        </Table>
    </section>
  )
}

export default ListTrackDaysComponent